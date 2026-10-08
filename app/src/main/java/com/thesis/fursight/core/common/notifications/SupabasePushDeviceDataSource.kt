package com.thesis.fursight.core.common.notifications

import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.rpc
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject

@Serializable
private data class RegisterPushDeviceParameters(
    @SerialName("p_installation_id") val installationId: String,
    @SerialName("p_fcm_token") val fcmToken: String,
    @SerialName("p_app_version") val appVersion: String? = null
)

@Serializable
private data class UnregisterPushDeviceParameters(
    @SerialName("p_installation_id") val installationId: String
)

class SupabasePushDeviceDataSource(
    private val auth: Auth,
    private val postgrest: Postgrest
) {
    suspend fun registerDevice(
        installationId: String,
        fcmToken: String,
        appVersion: String?
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val parameters = Json.encodeToJsonElement(
                RegisterPushDeviceParameters.serializer(),
                RegisterPushDeviceParameters(
                    installationId = installationId,
                    fcmToken = fcmToken,
                    appVersion = appVersion
                )
            ).jsonObject
            val response = postgrest.rpc(
                function = "register_push_device",
                parameters = parameters
            )
            Json.decodeFromString<String>(response.data)
        }
    }

    suspend fun unregisterDevice(installationId: String): Result<Boolean> =
        withContext(Dispatchers.IO) {
            runCatching {
                val parameters = Json.encodeToJsonElement(
                    UnregisterPushDeviceParameters.serializer(),
                    UnregisterPushDeviceParameters(installationId)
                ).jsonObject
                val response = postgrest.rpc(
                    function = "unregister_push_device",
                    parameters = parameters
                )
                Json.decodeFromString<Boolean>(response.data)
            }
        }
}