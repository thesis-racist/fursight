package com.thesis.fursight.feature.pets.presentation.state

import com.thesis.fursight.core.model.LogEntry
import com.thesis.fursight.core.model.LogType
import com.thesis.fursight.feature.pets.domain.model.VaccinationRecord
import com.thesis.fursight.feature.pets.domain.model.VaccineOption
import com.thesis.fursight.feature.pets.domain.model.PassportRecordType
import java.time.LocalDate

internal sealed interface DewormingHistoryItem {
    val date: LocalDate
    val key: String

    data class Medical(val record: VaccinationRecord) : DewormingHistoryItem {
        override val date = record.dateGiven
        override val key = "medical:${record.id}"
    }

    data class QuickLog(val log: LogEntry) : DewormingHistoryItem {
        override val date = log.date
        override val key = "quick:${log.id}"
    }
}

internal fun dewormingHistory(
    records: List<VaccinationRecord>,
    quickLogs: List<LogEntry>
): List<DewormingHistoryItem> {
    val treatments = records.filter { it.recordType == PassportRecordType.DEWORMING }
    val earlierLogs = quickLogs.filter { log ->
        log.type == LogType.DEWORM && treatments.none { record ->
            log.medicalRecordId == record.id ||
                (log.date == record.dateGiven && log.note.trim() == dewormingMirrorNote(record))
        }
    }
    return buildList<DewormingHistoryItem> {
        treatments.forEach { add(DewormingHistoryItem.Medical(it)) }
        earlierLogs.forEach { add(DewormingHistoryItem.QuickLog(it)) }
    }.sortedWith(compareByDescending<DewormingHistoryItem> { it.date }
            .thenBy { if (it is DewormingHistoryItem.Medical) 0 else 1 })
}

private fun dewormingMirrorNote(record: VaccinationRecord): String =
    if (record.vaccineName == "Deworming") {
        "Deworming recorded"
    } else {
        "Deworming recorded: ${record.vaccineName}"
    }

internal enum class PassportFilter(val label: String) {
    ALL("All"), REVIEW("To review"), RECORDED("Recorded")
}

internal enum class PassportSection(val label: String) {
    VACCINES("Vaccines"), DEWORMING("Deworming"), HISTORY("History"), CONDITIONS("Conditions")
}

internal enum class VaccineRecordStatus(val label: String) {
    DUE_REVIEW("Date to review"),
    RECORDED("Recorded"),
    DISCUSS("Discuss with vet"),
    NO_RECORD("No record yet"),
    ADD_OTHER("Add a record")
}

internal fun latestRecordFor(
    option: VaccineOption,
    records: List<VaccinationRecord>
): VaccinationRecord? = records.asSequence()
    .filter { it.recordType == PassportRecordType.VACCINATION && it.vaccineName == option.name }
    .maxByOrNull { it.dateGiven }

internal fun statusFor(
    option: VaccineOption,
    latest: VaccinationRecord?,
    today: LocalDate
): VaccineRecordStatus = when {
    latest?.nextDueOn?.let { !it.isAfter(today) } == true -> VaccineRecordStatus.DUE_REVIEW
    latest != null -> VaccineRecordStatus.RECORDED
    option.name == "Other vaccine" -> VaccineRecordStatus.ADD_OTHER
    option.discussWithVet -> VaccineRecordStatus.DISCUSS
    else -> VaccineRecordStatus.NO_RECORD
}

internal fun passportOptions(
    standard: List<VaccineOption>,
    records: List<VaccinationRecord>,
    filter: PassportFilter,
    today: LocalDate
): List<VaccineOption> {
    val knownNames = standard.map { it.name }.toSet()
    val custom = records.filter { it.recordType == PassportRecordType.VACCINATION }
        .map { it.vaccineName }.distinct()
        .filter { it !in knownNames }
        .map { VaccineOption(it, "Vaccine recorded from your vet's card", "spark", discussWithVet = true) }
    val options = standard.dropLast(1) + custom + standard.last()
    return options.filter { option ->
        val status = statusFor(option, latestRecordFor(option, records), today)
        when (filter) {
            PassportFilter.ALL -> true
            PassportFilter.REVIEW -> status == VaccineRecordStatus.DUE_REVIEW ||
                status == VaccineRecordStatus.NO_RECORD
            PassportFilter.RECORDED -> status == VaccineRecordStatus.RECORDED ||
                status == VaccineRecordStatus.DUE_REVIEW
        }
    }
}
