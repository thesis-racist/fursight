package com.thesis.fursight.feature.pets.data.remote

import com.thesis.fursight.feature.pets.domain.model.VaccinationRecord
import com.thesis.fursight.feature.pets.domain.model.PassportRecordType
import com.thesis.fursight.feature.pets.domain.repository.VaccinationRepository
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.postgrest.Postgrest
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import com.thesis.fursight.core.model.Species
import com.thesis.fursight.feature.pets.domain.model.VaccineOption
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher

class SupabaseVaccinationDataSource(
    private val auth: Auth,
    private val postgrest: Postgrest,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : VaccinationRepository {
    override suspend fun getVaccineCatalog(species: Species): Result<List<VaccineOption>> =
        withContext(ioDispatcher) {
            try {
                check(auth.currentUserOrNull() != null) { "User is not signed in" }
                val vaccines = postgrest.from("vaccines").select {
                    filter {
                        eq("species", species.name)
                        eq("is_selectable", true)
                    }
                }.decodeList<VaccineReferenceRow>()
                check(vaccines.isNotEmpty()) { "Vaccine reference catalog is unavailable" }
                val rules = postgrest.from("vaccination_rules").select {
                    filter { isIn("vaccine_id", vaccines.map { it.id }) }
                }.decodeList<VaccinationRuleRow>().associateBy { it.vaccineId }
                Result.success(vaccines.sortedBy { it.sortOrder }.map { it.toOption(rules[it.id]) })
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                Result.failure(IllegalStateException("Vaccine reference catalog is unavailable"))
            }
        }

    override suspend fun getRecords(petId: String): Result<List<VaccinationRecord>> = withContext(Dispatchers.IO) {
        runCatching {
            val userId = auth.currentUserOrNull()?.id ?: error("User is not signed in")
            postgrest.from("medical_records").select {
                filter {
                    eq("user_id", userId)
                    eq("pet_id", petId)
                }
            }.decodeList<VaccinationRow>()
                .filter { it.recordType == PassportRecordType.VACCINATION.name ||
                    it.recordType == PassportRecordType.DEWORMING.name }
                .map { it.toRecord() }
                .sortedWith(compareByDescending<VaccinationRecord> { it.dateGiven }.thenBy { it.vaccineName })
        }
    }

    override suspend fun addRecord(record: VaccinationRecord): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val userId = auth.currentUserOrNull()?.id ?: error("User is not signed in")
            postgrest.from("medical_records").insert(record.toRow(userId))
            Unit
        }
    }

    override suspend fun updateRecord(record: VaccinationRecord): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val userId = auth.currentUserOrNull()?.id ?: error("User is not signed in")
            val updatedRows = postgrest.from("medical_records")
                .update(record.toRow(userId)) {
                    select()
                    filter {
                        eq("id", record.id)
                        eq("user_id", userId)
                        eq("pet_id", record.petId)
                    }
                }
                .decodeList<VaccinationRow>()
            check(updatedRows.size == 1) { "Care record was not found." }
            Unit
        }
    }

    override suspend fun deleteRecord(recordId: String, petId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val userId = auth.currentUserOrNull()?.id ?: error("User is not signed in")
                val deletedRows = postgrest.from("medical_records").delete {
                    select()
                    filter {
                        eq("id", recordId)
                        eq("user_id", userId)
                        eq("pet_id", petId)
                    }
                }.decodeList<VaccinationRow>()
                check(deletedRows.size == 1) { "Care record was not found." }
                Unit
            }
        }
}

@Serializable
internal data class VaccinationRow(
    val id: String,
    @SerialName("user_id") val userId: String,
    @SerialName("pet_id") val petId: String,
    @SerialName("record_type") val recordType: String,
    val title: String,
    @SerialName("occurred_on") val occurredOn: String,
    @SerialName("provider_name") val providerName: String? = null,
    @SerialName("next_due_on") val nextDueOn: String? = null,
    val notes: String = "",
    @SerialName("administering_veterinarian") val administeringVeterinarian: String? = null,
    @SerialName("prc_number") val prcNumber: String? = null,
    @SerialName("expires_on") val expiresOn: String? = null,
    @SerialName("product_name") val productName: String? = null
)

internal fun VaccinationRow.toRecord() = VaccinationRecord(
    id = id,
    petId = petId,
    vaccineName = title,
    dateGiven = LocalDate.parse(occurredOn),
    providerName = providerName,
    nextDueOn = nextDueOn?.let(LocalDate::parse),
    notes = notes,
    recordType = PassportRecordType.valueOf(recordType),
    administeringVeterinarian = administeringVeterinarian,
    prcNumber = prcNumber,
    expiresOn = expiresOn?.let(LocalDate::parse),
    productName = productName
)

internal fun VaccinationRecord.toRow(userId: String) = VaccinationRow(
    id = id,
    userId = userId,
    petId = petId,
    recordType = recordType.name,
    title = vaccineName,
    occurredOn = dateGiven.toString(),
    providerName = providerName,
    nextDueOn = nextDueOn?.toString(),
    notes = notes,
    administeringVeterinarian = administeringVeterinarian,
    prcNumber = prcNumber,
    expiresOn = expiresOn?.toString(),
    productName = productName
)
