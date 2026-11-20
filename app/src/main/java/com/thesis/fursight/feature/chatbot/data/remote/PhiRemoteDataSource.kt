package com.thesis.fursight.feature.chatbot.data.remote

import com.thesis.fursight.BuildConfig
import com.thesis.fursight.feature.chatbot.domain.model.ChatConversation
import com.thesis.fursight.feature.chatbot.domain.model.ChatFeedback
import com.thesis.fursight.feature.chatbot.domain.model.FeedbackReason
import com.thesis.fursight.feature.chatbot.domain.model.ChatServiceException
import com.thesis.fursight.feature.chatbot.domain.model.ChatMessage
import com.thesis.fursight.feature.chatbot.domain.model.ChatReply
import com.thesis.fursight.feature.chatbot.domain.model.ChatRole
import io.github.jan.supabase.auth.Auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.time.LocalDate
import kotlin.coroutines.resumeWithException

class PhiRemoteDataSource(
    private val auth: Auth,
    private val client: OkHttpClient
) {
    private val sendClient = client.newBuilder().retryOnConnectionFailure(false).build()

    suspend fun sendMessage(
        selectedPetIds: List<String>,
        userMessage: String,
        conversationId: String?,
        saveHistory: Boolean,
        requestId: String
    ): Result<ChatReply> = runCatching {
        val payload = JSONObject().apply {
            put("userMessage", userMessage)
            put("selectedPetIds", JSONArray(selectedPetIds))
            put("persistHistory", saveHistory)
            put("requestId", requestId)
            if (conversationId != null) put("conversationId", conversationId)
            // The phone's date, so the server counts "today" the same way Home does.
            put("localDate", LocalDate.now().toString())
        }
        val request = authorizedRequest(functionUrl())
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()
        val response = JSONObject(executeChat(request))
        ChatReply(
            text = response.getString("reply"),
            conversationId = if (response.isNull("conversationId")) {
                null
            } else {
                response.optString("conversationId").takeIf { it.isNotBlank() }
            },
            messageId = if (response.isNull("messageId")) {
                null
            } else {
                response.optString("messageId").takeIf { it.isNotBlank() }
            },
            historySaved = response.optBoolean("historySaved", false),
            focusPetIds = response.optJSONArray("focusPetIds")?.let { ids ->
                (0 until ids.length()).mapNotNull { ids.optString(it).takeIf(String::isNotBlank) }
            }.orEmpty(),
            sourceCitation = sourceCitation(response, "source")
        )
    }

    /**
     * Conversations with what the history screen needs to organise them: the pets they were
     * about, the latest reply as a preview and the message count, in one request (PostgREST
     * embeds the owner's own messages under RLS). If that richer request fails, the plain
     * list is loaded instead so history never disappears.
     */
    suspend fun getConversations(): Result<List<ChatConversation>> = withContext(Dispatchers.IO) {
        runCatching {
            runCatching { loadConversations(detailed = true) }
                .getOrElse { loadConversations(detailed = false) }
        }
    }

    private fun loadConversations(detailed: Boolean): List<ChatConversation> {
        val url = restUrl("chat_conversations").newBuilder()
            .addQueryParameter(
                "select",
                if (detailed) {
                    "id,title,last_message_at," +
                        "latest:chat_messages(content,role)," +
                        "pets:chat_messages(context_pet_ids)"
                } else {
                    "id,title,last_message_at"
                }
            )
            .addQueryParameter("order", "last_message_at.desc")
            .addQueryParameter("limit", "100")
            .apply {
                if (detailed) {
                    addQueryParameter("latest.order", "created_at.desc")
                    addQueryParameter("latest.limit", "1")
                }
            }
            .build()
        val rows = JSONArray(executeRaw(authorizedRequest(url.toString()).get().build()))
        return (0 until rows.length()).map { index ->
            val row = rows.getJSONObject(index)
            val petRows = row.optJSONArray("pets")
            ChatConversation(
                id = row.getString("id"),
                title = row.getString("title"),
                lastMessageAt = row.getString("last_message_at"),
                petIds = petRows?.let { messages ->
                    (0 until messages.length()).flatMap { i ->
                        messages.optJSONObject(i)?.optJSONArray("context_pet_ids")
                            ?.let { ids -> (0 until ids.length()).map(ids::getString) }
                            .orEmpty()
                    }.distinct()
                }.orEmpty(),
                preview = row.optJSONArray("latest")?.optJSONObject(0)
                    ?.optString("content")?.takeIf { it.isNotBlank() },
                messageCount = petRows?.length() ?: 0
            )
        }
    }

    /**
     * A saved conversation's messages, each reply with its source line. If the request that
     * includes the source line fails (a server without that column yet), the messages are
     * loaded without it, so history never disappears.
     */
    suspend fun getMessages(conversationId: String): Result<List<ChatMessage>> = withContext(Dispatchers.IO) {
        runCatching {
            runCatching { loadMessages(conversationId, withSource = true) }
                .getOrElse { loadMessages(conversationId, withSource = false) }
        }
    }

    private fun loadMessages(conversationId: String, withSource: Boolean): List<ChatMessage> {
        val url = restUrl("chat_messages")
            .newBuilder()
            .addQueryParameter(
                "select",
                "id,role,content,created_at,context_pet_ids," +
                    (if (withSource) "source_citation," else "") +
                    "chat_message_feedback(rating,reason)"
            )
            .addQueryParameter("conversation_id", "eq.$conversationId")
            .addQueryParameter("order", "created_at.asc,id.asc")
            .addQueryParameter("limit", "200")
            .build()
        val rows = JSONArray(executeRaw(authorizedRequest(url.toString()).get().build()))
        return (0 until rows.length()).map { index ->
            val row = rows.getJSONObject(index)
            ChatMessage(
                role = if (row.getString("role") == "USER") ChatRole.USER else ChatRole.AI,
                text = row.getString("content"),
                id = row.getString("id"),
                createdAt = row.getString("created_at"),
                contextPetIds = row.optJSONArray("context_pet_ids")?.let { ids ->
                    (0 until ids.length()).map(ids::getString)
                }.orEmpty(),
                feedback = parseFeedback(row.opt("chat_message_feedback")),
                feedbackReason = parseFeedbackReason(row.opt("chat_message_feedback")),
                sourceCitation = sourceCitation(row, "source_citation")
            )
        }
    }

    /** The reply's source line; null when the field is missing, null or blank. */
    private fun sourceCitation(json: JSONObject, key: String): String? =
        if (json.isNull(key)) null else json.optString(key).trim().takeIf { it.isNotEmpty() }

    /** Saves a new rating on an assistant message. */
    suspend fun insertFeedback(messageId: String, feedback: ChatFeedback): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val body = JSONObject()
                    .put("message_id", messageId)
                    .put("rating", feedback.name)
                    .toString().toRequestBody(JSON_MEDIA_TYPE)
                executeRaw(authorizedRequest(restUrl("chat_message_feedback").toString()).post(body).build())
                Unit
            }
        }

    /**
     * Changes an existing rating. A reason only explains a thumbs-down, so any change of
     * rating also clears the reason (the database rejects a reason on a thumbs-up).
     */
    suspend fun updateFeedback(messageId: String, feedback: ChatFeedback): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = restUrl("chat_message_feedback").newBuilder()
                    .addQueryParameter("message_id", "eq.$messageId").build()
                val body = JSONObject()
                    .put("rating", feedback.name)
                    .put("reason", JSONObject.NULL)
                    .toString().toRequestBody(JSON_MEDIA_TYPE)
                executeRaw(authorizedRequest(url.toString()).patch(body).build())
                Unit
            }
        }

    /** Saves (or clears with null) why a thumbs-down reply was not helpful. */
    suspend fun updateFeedbackReason(messageId: String, reason: FeedbackReason?): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = restUrl("chat_message_feedback").newBuilder()
                    .addQueryParameter("message_id", "eq.$messageId").build()
                val body = JSONObject().put("reason", reason?.name ?: JSONObject.NULL)
                    .toString().toRequestBody(JSON_MEDIA_TYPE)
                executeRaw(authorizedRequest(url.toString()).patch(body).build())
                Unit
            }
        }

    /** Removes the rating when the owner taps the same thumb again. */
    suspend fun deleteFeedback(messageId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val url = restUrl("chat_message_feedback").newBuilder()
                .addQueryParameter("message_id", "eq.$messageId").build()
            executeRaw(authorizedRequest(url.toString()).delete().build())
            Unit
        }
    }

    // PostgREST embeds a one-to-one relation as an object, older servers as an array.
    private fun parseFeedback(value: Any?): ChatFeedback? {
        val row = when (value) {
            is JSONObject -> value
            is JSONArray -> value.optJSONObject(0)
            else -> null
        } ?: return null
        return ChatFeedback.entries.firstOrNull { it.name == row.optString("rating") }
    }

    private fun parseFeedbackReason(value: Any?): FeedbackReason? {
        val row = when (value) {
            is JSONObject -> value
            is JSONArray -> value.optJSONObject(0)
            else -> null
        } ?: return null
        return FeedbackReason.entries.firstOrNull { it.name == row.optString("reason") }
    }

    suspend fun renameConversation(conversationId: String, title: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val url = restUrl("chat_conversations")
                .newBuilder()
                .addQueryParameter("id", "eq.$conversationId")
                .build()
            val body = JSONObject().put("title", title).toString().toRequestBody(JSON_MEDIA_TYPE)
            executeRaw(authorizedRequest(url.toString()).patch(body).build())
            Unit
        }
    }

    suspend fun deleteConversation(conversationId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val url = restUrl("chat_conversations")
                .newBuilder()
                .addQueryParameter("id", "eq.$conversationId")
                .build()
            executeRaw(authorizedRequest(url.toString()).delete().build())
            Unit
        }
    }

    private fun functionUrl(): String =
        "${BuildConfig.SUPABASE_URL.trimEnd('/')}/functions/v1/pet-care-chat"

    private fun restUrl(table: String) =
        "${BuildConfig.SUPABASE_URL.trimEnd('/')}/rest/v1/$table".toHttpUrl()

    private fun authorizedRequest(url: String): Request.Builder {
        val token = auth.currentSessionOrNull()?.accessToken
            ?: throw ChatServiceException("Your session expired. Please sign in again.")
        return Request.Builder()
            .url(url)
            .addHeader("Content-Type", "application/json")
            .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
            .addHeader("Authorization", "Bearer $token")
    }

    private suspend fun executeChat(request: Request): String = suspendCancellableCoroutine { continuation ->
        val call = sendClient.newCall(request)
        continuation.invokeOnCancellation { call.cancel() }
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                continuation.resumeWithException(e)
            }

            override fun onResponse(call: Call, response: Response) {
                continuation.resumeWith(runCatching { response.use { it.readBody() } })
            }
        })
    }

    private fun executeRaw(request: Request): String =
        client.newCall(request).execute().use { it.readBody() }

    private fun Response.readBody(): String {
        if (isSuccessful) return body?.string().orEmpty()
        throw when (code) {
            401 -> ChatServiceException("Your session expired. Please sign in again.")
            429 -> ChatServiceException("You've reached the AI request limit. Please try again later.")
            408, 504 -> ChatServiceException("FurSight AI took too long to reply.", canRetry = true)
            502, 503 -> ChatServiceException("FurSight AI is temporarily unavailable.", canRetry = true)
            else -> ChatServiceException(
                "FurSight AI couldn't complete that request.",
                canRetry = code >= 500
            )
        }
    }

    private companion object {
        val JSON_MEDIA_TYPE = "application/json".toMediaType()
    }
}
