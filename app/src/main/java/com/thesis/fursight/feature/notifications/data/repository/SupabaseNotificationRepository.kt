package com.thesis.fursight.feature.notifications.data.repository

import com.thesis.fursight.feature.notifications.domain.model.AppNotification
import com.thesis.fursight.feature.notifications.domain.repository.NotificationRepository
import com.thesis.fursight.feature.notifications.data.push.PushRegistration
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.postgrest.Postgrest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import io.github.jan.supabase.postgrest.query.Order
import java.time.Instant
import java.time.LocalDate

private const val INBOX_LIMIT = 100L

@Serializable
data class NotificationRow(
    val id: String,
    @SerialName("user_id") val userId: String,
    @SerialName("pet_id") val petId: String? = null,
    @SerialName("medical_record_id") val medicalRecordId: String? = null,
    val title: String,
    val message: String,
    @SerialName("notification_type") val type: String,
    @SerialName("due_on") val dueOn: String? = null,
    @SerialName("lead_days") val leadDays: Int? = null,
    @SerialName("created_at") val createdAt: String,
    @SerialName("read_at") val readAt: String? = null,
    @SerialName("dismissed_at") val dismissedAt: String? = null
)

class SupabaseNotificationRepository(
    private val auth: Auth,
    private val postgrest: Postgrest,
    private val pushRegistration: PushRegistration
) : NotificationRepository {
    /**
     * The newest [INBOX_LIMIT] notifications that were not dismissed. Filtering, ordering and
     * the limit run in the database, so dismissed history is never downloaded.
     */
    override suspend fun load(): Result<List<AppNotification>> = withContext(Dispatchers.IO) {
        runCatching {
            val userId = requireNotNull(auth.currentUserOrNull()?.id)
            postgrest.from("notifications").select {
                filter {
                    eq("user_id", userId)
                    exact("dismissed_at", null)
                }
                order("created_at", Order.DESCENDING)
                limit(INBOX_LIMIT)
            }.decodeList<NotificationRow>()
                .map { row ->
                    AppNotification(
                        id = row.id,
                        title = row.title,
                        message = row.message,
                        type = row.type,
                        createdAt = row.createdAt,
                        isRead = row.readAt != null,
                        petId = row.petId,
                        dueOn = row.dueOn?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                    )
                }
        }
    }

    /** Hides a notification from the inbox; clients may only set read_at and dismissed_at. */
    override suspend fun dismiss(ids: List<String>): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val userId = requireNotNull(auth.currentUserOrNull()?.id)
            if (ids.isEmpty()) return@runCatching
            postgrest.from("notifications").update({
                set("dismissed_at", Instant.now().toString())
            }) {
                filter {
                    eq("user_id", userId)
                    isIn("id", ids)
                }
            }
            Unit
        }
    }

    override suspend fun markRead(id: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val userId = requireNotNull(auth.currentUserOrNull()?.id)
            postgrest.from("notifications").update({
                set("read_at", Instant.now().toString())
            }) {
                filter {
                    eq("id", id)
                    eq("user_id", userId)
                }
            }
            Unit
        }
    }

    /** One request for every unread notification, instead of one request per notification. */
    override suspend fun markAllRead(ids: List<String>): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val userId = requireNotNull(auth.currentUserOrNull()?.id)
            if (ids.isEmpty()) return@runCatching
            postgrest.from("notifications").update({
                set("read_at", Instant.now().toString())
            }) {
                filter {
                    eq("user_id", userId)
                    isIn("id", ids)
                }
            }
            Unit
        }
    }

    override suspend fun registerPushIfAllowed(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching { pushRegistration.registerIfAllowed() }
    }

    override suspend fun updateDeliveryPreferences(
        notificationsEnabled: Boolean,
        remindersEnabled: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val userId = requireNotNull(auth.currentUserOrNull()?.id)
            postgrest.from("notification_preferences").update({
                set("notifications_enabled", notificationsEnabled)
                set("reminders_enabled", remindersEnabled)
            }) {
                filter { eq("user_id", userId) }
            }
            if (notificationsEnabled) pushRegistration.registerIfAllowed()
            else pushRegistration.unregister()
            Unit
        }
    }

    override suspend fun unregisterPush(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching { pushRegistration.unregister() }
    }
}
