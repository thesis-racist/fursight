package com.thesis.fursight.feature.logs.data.remote

import com.thesis.fursight.core.model.LogDraft
import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.feature.logs.data.HealthLogRow
import com.thesis.fursight.feature.logs.data.toInsertRow
import com.thesis.fursight.feature.logs.data.toLogEntry
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.postgrest.Postgrest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID

class SupabaseLogDataSource(
    private val auth: Auth,
    private val postgrest: Postgrest
) {
    suspend fun getLogsForCurrentUser():
        Result<List<LogEntry>> =
        runOnIo {
            val userId = requireCurrentUserId()

            postgrest.from("health_logs")
                .select {
                    filter {
                        eq("user_id", userId)
                    }
                }
                .decodeList<HealthLogRow>()
                .map { row ->
                    row.toLogEntry()
                }
                .sortedWith(
                    compareByDescending<LogEntry> {
                        it.date
                    }.thenByDescending {
                        it.createdAtMillis
                    }
                )
        }

    suspend fun createLog(
        draft: LogDraft
    ): Result<LogEntry> =
        runOnIo {
            val userId = requireCurrentUserId()
            val row = draft.toInsertRow(
                id = UUID.randomUUID().toString(),
                userId = userId
            )

            postgrest.from("health_logs")
                .insert(row) {
                    select()
                }
                .decodeSingle<HealthLogRow>()
                .toLogEntry()
        }

    suspend fun syncMedicalRecordLog(
        draft: LogDraft
    ): Result<LogEntry> =
        runOnIo {
            val userId = requireCurrentUserId()
            val medicalRecordId = draft.medicalRecordId
                ?: error("Medical record identifier is required.")
            val existing = postgrest.from("health_logs")
                .select {
                    filter {
                        eq("user_id", userId)
                        eq("pet_id", draft.petId)
                        eq("medical_record_id", medicalRecordId)
                    }
                }
                .decodeList<HealthLogRow>()
                .singleOrNull()

            if (existing == null) {
                val row = draft.toInsertRow(
                    id = UUID.randomUUID().toString(),
                    userId = userId
                )
                postgrest.from("health_logs")
                    .insert(row) {
                        select()
                    }
                    .decodeSingle<HealthLogRow>()
                    .toLogEntry()
            } else {
                postgrest.from("health_logs")
                    .update(
                        {
                            set("logged_on", draft.date.toString())
                            set("note", draft.note.trim())
                        }
                    ) {
                        select()
                        filter {
                            eq("id", existing.id)
                            eq("user_id", userId)
                        }
                    }
                    .decodeSingleOrNull<HealthLogRow>()
                    ?.toLogEntry()
                    ?: error("Linked health log was not found.")
            }
        }

    suspend fun updateLogNote(
        logId: String,
        note: String
    ): Result<LogEntry> =
        runOnIo {
            val userId = requireCurrentUserId()
            val normalizedNote = note.trim()

            require(
                normalizedNote.length <=
                    LogDraft.MAX_NOTE_LENGTH
            ) {
                "Log note is too long."
            }

            postgrest.from("health_logs")
                .update(
                    {
                        set(
                            "note",
                            normalizedNote
                        )
                    }
                ) {
                    select()
                    filter {
                        eq("id", logId)
                        eq("user_id", userId)
                    }
                }
                .decodeSingleOrNull<HealthLogRow>()
                ?.toLogEntry()
                ?: error(
                    "Health log was not found."
                )
        }

    /**
     * Changes what a log says: its value (category_code / numeric_value) and note. The type,
     * pet and date stay fixed; the table's value-shape check rejects a value that does not
     * fit the log type, so an edit can never store a malformed row.
     */
    suspend fun updateLogValue(
        logId: String,
        categoryCode: String?,
        numericValue: Double?,
        note: String
    ): Result<LogEntry> =
        runOnIo {
            val userId = requireCurrentUserId()
            val normalizedNote = note.trim()
            require(normalizedNote.length <= LogDraft.MAX_NOTE_LENGTH) { "Log note is too long." }

            postgrest.from("health_logs")
                .update(
                    {
                        set("category_code", categoryCode)
                        set("numeric_value", numericValue)
                        set("note", normalizedNote)
                    }
                ) {
                    select()
                    filter {
                        eq("id", logId)
                        eq("user_id", userId)
                    }
                }
                .decodeSingleOrNull<HealthLogRow>()
                ?.toLogEntry()
                ?: error("Health log was not found.")
        }

    suspend fun deleteLog(
        logId: String
    ): Result<Unit> =
        runOnIo {
            val userId = requireCurrentUserId()

            val deletedRows =
                postgrest.from("health_logs")
                    .delete {
                        select()
                        filter {
                            eq("id", logId)
                            eq("user_id", userId)
                        }
                    }
                    .decodeList<HealthLogRow>()

            check(deletedRows.size == 1) {
                "Health log was not found."
            }
        }

    private fun requireCurrentUserId(): String {
        return auth.currentUserOrNull()?.id
            ?: error("User not authenticated.")
    }

    private suspend fun <T> runOnIo(
        operation: suspend () -> T
    ): Result<T> {
        return withContext(Dispatchers.IO) {
            try {
                Result.success(operation())
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Result.failure(exception)
            }
        }
    }
}
