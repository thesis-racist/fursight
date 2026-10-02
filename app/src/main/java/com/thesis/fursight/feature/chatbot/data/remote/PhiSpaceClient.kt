package com.thesis.fursight.feature.chatbot.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

data class PhiSpaceMessage(val role: String, val content: String)

class PhiSpaceClient(
    private val client: OkHttpClient,
    private val baseUrl: String = "https://kisho00-base-model.hf.space"
) {
    suspend fun chat(messages: List<PhiSpaceMessage>): String = withContext(Dispatchers.IO) {
        val messageArray = JSONArray().apply {
            messages.forEach { message ->
                put(JSONObject().put("role", message.role).put("content", message.content))
            }
        }
        val payload = JSONObject()
            .put("messages_json", messageArray.toString())
            .put("max_new_tokens", 512)
        val startRequest = Request.Builder()
            .url("${baseUrl.trimEnd('/')}/gradio_api/call/v2/chat")
            .post(payload.toString().toRequestBody("application/json".toMediaType()))
            .build()
        val eventId = client.newCall(startRequest).execute().use { response ->
            if (!response.isSuccessful) throw IOException("FurSight AI is unavailable. Please try again.")
            val body = response.body?.string() ?: throw IOException("FurSight AI returned no response.")
            JSONObject(body).optString("event_id")
        }
        if (!eventId.matches(Regex("[A-Za-z0-9_-]+"))) {
            throw IOException("FurSight AI returned an invalid response.")
        }
        val resultRequest = Request.Builder()
            .url("${baseUrl.trimEnd('/')}/gradio_api/call/chat/$eventId")
            .get()
            .build()
        client.newCall(resultRequest).execute().use { response ->
            if (!response.isSuccessful) throw IOException("FurSight AI is unavailable. Please try again.")
            val reader = response.body?.charStream()?.buffered()
                ?: throw IOException("FurSight AI returned no response.")
            var event = ""
            var data = ""
            while (true) {
                val line = reader.readLine() ?: break
                when {
                    line.startsWith("event:") -> event = line.substringAfter(':').trim()
                    line.startsWith("data:") -> data += line.substringAfter(':').trimStart()
                    line.isBlank() -> {
                        if (event == "complete") {
                            val answer = JSONArray(data).optString(0).trim()
                            if (answer.isNotEmpty()) return@withContext answer
                            throw IOException("FurSight AI returned an empty answer.")
                        }
                        if (event == "error") throw IOException("FurSight AI is unavailable. Please try again.")
                        event = ""
                        data = ""
                    }
                }
            }
            throw IOException("FurSight AI did not finish its response. Please try again.")
        }
    }
}
