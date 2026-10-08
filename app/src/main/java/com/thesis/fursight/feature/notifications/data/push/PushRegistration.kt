package com.thesis.fursight.feature.notifications.data.push

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.edit
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.messaging.FirebaseMessaging
import com.thesis.fursight.BuildConfig
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.postgrest.Postgrest
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class PushRegistration(
    private val context: Context,
    private val auth: Auth,
    private val postgrest: Postgrest
) {
    fun canNotify(): Boolean = NotificationManagerCompat.from(context).areNotificationsEnabled() &&
        (Build.VERSION.SDK_INT < 33 ||
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)

    fun isConfigured(): Boolean = listOf(
        BuildConfig.FIREBASE_APP_ID,
        BuildConfig.FIREBASE_API_KEY,
        BuildConfig.FIREBASE_PROJECT_ID,
        BuildConfig.FIREBASE_SENDER_ID
    ).all { it.isNotBlank() }

    suspend fun registerIfAllowed() {
        if (!canNotify() || !isConfigured() || auth.currentUserOrNull() == null) return
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(
                context,
                FirebaseOptions.Builder()
                    .setApplicationId(BuildConfig.FIREBASE_APP_ID)
                    .setApiKey(BuildConfig.FIREBASE_API_KEY)
                    .setProjectId(BuildConfig.FIREBASE_PROJECT_ID)
                    .setGcmSenderId(BuildConfig.FIREBASE_SENDER_ID)
                    .build()
            )
        }
        val token = suspendCancellableCoroutine<String> { continuation ->
            FirebaseMessaging.getInstance().token
                .addOnSuccessListener { continuation.resume(it) }
                .addOnFailureListener { continuation.resumeWithException(it) }
        }
        registerToken(token)
    }

    suspend fun registerToken(token: String) {
        if (!canNotify() || auth.currentUserOrNull() == null) return
        postgrest.rpc(
            function = "register_push_device",
            parameters = buildJsonObject {
                put("p_installation_id", installationId())
                put("p_fcm_token", token)
                put("p_app_version", BuildConfig.VERSION_NAME)
            }
        )
    }

    suspend fun unregister() {
        if (auth.currentUserOrNull() == null) return
        postgrest.rpc(
            function = "unregister_push_device",
            parameters = buildJsonObject { put("p_installation_id", installationId()) }
        )
    }

    private fun installationId(): String {
        val prefs = context.getSharedPreferences("push_installation", Context.MODE_PRIVATE)
        return prefs.getString("id", null) ?: UUID.randomUUID().toString().also {
            prefs.edit { putString("id", it) }
        }
    }
}
