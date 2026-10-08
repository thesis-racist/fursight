package com.thesis.fursight.core.common.notifications

import com.thesis.fursight.core.domain.PushDeviceRepository
import io.github.jan.supabase.auth.Auth
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class DefaultPushDeviceRepository(
    private val auth: Auth,
    private val installationStore: InstallationIdStore,
    private val dataSource: SupabasePushDeviceDataSource,
    private val tokenProvider: suspend () -> String?,
    private val appVersionProvider: () -> String?
) : PushDeviceRepository {
    private val lastSyncedToken = AtomicReference<String?>(null)

    override suspend fun syncCurrentToken(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (auth.currentUserOrNull() == null) return@runCatching Unit
            val token = runCatching { tokenProvider() }.getOrNull()?.trim().orEmpty()
            if (!isValidFcmToken(token)) return@runCatching Unit
            if (lastSyncedToken.get() == token) return@runCatching Unit
            val installationId = installationStore.getOrCreate()
            dataSource.registerDevice(
                installationId = installationId,
                fcmToken = token,
                appVersion = sanitizeAppVersion(appVersionProvider())
            ).getOrThrow()
            lastSyncedToken.set(token)
            Unit
        }
    }

    override suspend fun unregisterCurrentDevice(): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                lastSyncedToken.set(null)
                val installationId = runCatching { installationStore.peek() }.getOrNull()
                    ?: return@runCatching Unit
                runCatching { dataSource.unregisterDevice(installationId) }
                Unit
            }
        }
}