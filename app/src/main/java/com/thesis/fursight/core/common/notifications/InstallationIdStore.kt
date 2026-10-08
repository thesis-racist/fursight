package com.thesis.fursight.core.common.notifications

import android.content.Context
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class InstallationIdStore(
    context: Context,
    fileName: String = DEFAULT_FILE_NAME,
    testDir: File? = null
) {
    private val appContext = context.applicationContext
    private val idFile = File(testDir ?: appContext.noBackupFilesDir, fileName)
    private val fileLock = Any()

    suspend fun getOrCreate(): String = withContext(Dispatchers.IO) {
        synchronized(fileLock) {
            readValidId() ?: UUID.randomUUID().toString().also { writeId(it) }
        }
    }

    suspend fun peek(): String? = withContext(Dispatchers.IO) {
        synchronized(fileLock) { readValidId() }
    }

    private fun readValidId(): String? {
        if (!idFile.exists()) return null
        return runCatching {
            idFile.readText().trim().takeIf { parseUuid(it) }
        }.getOrNull()
    }

    private fun writeId(id: String) {
        runCatching {
            idFile.parentFile?.mkdirs()
            idFile.writeText(id)
        }
    }

    private fun parseUuid(value: String): Boolean {
        if (value.isEmpty()) return false
        return runCatching { UUID.fromString(value) }.isSuccess
    }

    companion object {
        private const val DEFAULT_FILE_NAME = "push_installation_id"
    }
}