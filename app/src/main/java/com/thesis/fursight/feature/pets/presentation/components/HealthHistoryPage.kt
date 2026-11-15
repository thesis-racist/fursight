package com.thesis.fursight.feature.pets.presentation.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.core.ui.theme.FursightTheme
import com.thesis.fursight.feature.pets.domain.model.HealthAttachment
import com.thesis.fursight.feature.pets.domain.model.HealthRecord
import com.thesis.fursight.feature.pets.domain.model.HealthRecordType
import com.thesis.fursight.feature.pets.domain.model.HealthStatus

/** Ongoing illnesses and medication courses that are still running, newest first. */
internal fun ongoingRecords(records: List<HealthRecord>): List<HealthRecord> =
    records.filter { it.type.hasStatus && it.status != HealthStatus.RESOLVED }

/** Everything else for the timeline, filtered by type and grouped by year (newest first). */
internal fun historyByYear(records: List<HealthRecord>, type: HealthRecordType?): List<Pair<Int, List<HealthRecord>>> =
    records.filter { type == null || it.type == type }
        .sortedByDescending { it.date }
        .groupBy { it.date.year }
        .toList()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HealthHistoryPage(
    pet: Pet,
    records: List<HealthRecord>,
    isLoading: Boolean,
    isSaving: Boolean,
    errorMessage: String?,
    onRetry: () -> Unit,
    onSave: (HealthRecord, isNew: Boolean, onSaved: () -> Unit) -> Unit,
    onDelete: (HealthRecord, onDeleted: () -> Unit) -> Unit,
    onAddPhoto: (HealthRecord, Uri) -> Unit,
    onDeletePhoto: (HealthRecord, HealthAttachment) -> Unit,
    loadPhotoUrl: suspend (HealthAttachment) -> String?,
    onClearError: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var filterName by rememberSaveable(pet.id) { mutableStateOf<String?>(null) }
    val filter = filterName?.let { HealthRecordType.valueOf(it) }
    var formType by remember { mutableStateOf<HealthRecordType?>(null) }
    var editing by remember { mutableStateOf<HealthRecord?>(null) }
    var openRecordId by remember { mutableStateOf<String?>(null) }
    var deleting by remember { mutableStateOf<HealthRecord?>(null) }
    val ongoing = ongoingRecords(records)
    // Ongoing items sit in their own section; a type filter shows everything of that type.
    val years = historyByYear(if (filter == null) records - ongoing.toSet() else records, filter)
    val openRecord = records.firstOrNull { it.id == openRecordId }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("health_history_page"),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "add") {
            Button(onClick = { onClearError(); formType = filter ?: HealthRecordType.ILLNESS },
                modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Add illness, checkup or medicine")
            }
        }
        if (ongoing.isNotEmpty()) {
            item(key = "ongoing_title") { PassportSectionLabel("Ongoing now") }
            items(ongoing, key = { "ongoing_${it.id}" }) { record ->
                HealthRecordCard(record, highlight = true, onClick = { openRecordId = record.id })
            }
        }
        item(key = "filters") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                item { FilterChip(selected = filter == null, onClick = { filterName = null }, label = { Text("All") }) }
                items(HealthRecordType.entries) { type ->
                    FilterChip(
                        selected = filter == type,
                        onClick = { filterName = if (filter == type) null else type.name },
                        label = { Text(type.label) },
                        leadingIcon = { Icon(type.icon(), contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                }
            }
        }
        when {
            isLoading && records.isEmpty() -> item(key = "loading") {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            errorMessage != null && records.isEmpty() -> item(key = "error") {
                Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(errorMessage, color = colors.onSurfaceVariant)
                    OutlinedButton(onClick = onRetry) { Text("Try again") }
                }
            }
            years.isEmpty() -> item(key = "empty") {
                Column(Modifier.fillMaxWidth().padding(vertical = 32.dp, horizontal = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.HistoryEdu, contentDescription = null, tint = colors.primary,
                        modifier = Modifier.size(36.dp))
                    Text(if (filter == null) "No health history yet" else "No ${filter.label.lowercase()} records yet",
                        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    PassportHint("Record past illnesses, checkups and medicines so ${pet.name}'s passport is complete.")
                }
            }
            else -> years.forEach { (year, items) ->
                item(key = "year_$year") { PassportSectionLabel(year.toString(), Modifier.padding(top = 8.dp)) }
                items(items, key = { it.id }) { record ->
                    HealthRecordCard(record, highlight = false, onClick = { openRecordId = record.id })
                }
            }
        }
    }

    openRecord?.let { record ->
        HealthRecordDetailSheet(
            record = record, isSaving = isSaving, errorMessage = errorMessage,
            onDismiss = { openRecordId = null },
            onEdit = { onClearError(); editing = record; openRecordId = null },
            onDelete = { deleting = record },
            onAddPhoto = { uri -> onAddPhoto(record, uri) },
            onDeletePhoto = { onDeletePhoto(record, it) },
            loadPhotoUrl = loadPhotoUrl
        )
    }
    val formRecord = editing
    val newType = formType
    if (formRecord != null || newType != null) {
        HealthRecordForm(
            pet = pet, record = formRecord, initialType = formRecord?.type ?: newType ?: HealthRecordType.ILLNESS,
            isSaving = isSaving, errorMessage = errorMessage,
            onDismiss = { editing = null; formType = null; onClearError() },
            onSave = { record ->
                onSave(record, formRecord == null) {
                    editing = null
                    formType = null
                    openRecordId = record.id
                }
            }
        )
    }
    deleting?.let { record ->
        AlertDialog(
            onDismissRequest = { if (!isSaving) deleting = null },
            title = { Text("Delete this ${record.type.label.lowercase()}?") },
            text = {
                Text("\"${record.title}\" and its ${record.attachments.size} photo" +
                    "${if (record.attachments.size == 1) "" else "s"} will be removed. This can't be undone.")
            },
            confirmButton = {
                TextButton(enabled = !isSaving, onClick = {
                    onDelete(record) { deleting = null; openRecordId = null }
                }) { Text("Delete", color = colors.error) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }, enabled = !isSaving) { Text("Cancel") } }
        )
    }
}

@Composable
private fun HealthRecordCard(record: HealthRecord, highlight: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val status = FursightTheme.colors
    Surface(
        onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, if (highlight) status.warning.copy(alpha = 0.45f) else colors.outlineVariant.copy(alpha = 0.5f))
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
            Box(Modifier.size(42.dp).clip(CircleShape).background(colors.primaryContainer),
                contentAlignment = Alignment.Center) {
                Icon(record.type.icon(), contentDescription = null, tint = colors.onPrimaryContainer)
            }
            Column(Modifier.weight(1f).padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(record.title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    statusLabel(record)?.let { (text, ongoing) ->
                        Surface(shape = RoundedCornerShape(50),
                            color = if (ongoing) status.warningContainer else status.successContainer) {
                            Text(text, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold,
                                color = if (ongoing) status.onWarningContainer else status.onSuccessContainer)
                        }
                    }
                }
                Text(listOfNotNull(record.type.label, record.date.format(PassportDateFormat), record.clinic)
                    .joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                record.nextDueOn?.let {
                    Text("Next checkup · ${it.format(PassportDateFormat)}", style = MaterialTheme.typography.labelMedium,
                        color = colors.primary, fontWeight = FontWeight.Medium)
                }
                if (record.attachments.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Photo, contentDescription = null, tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(14.dp))
                        Text(" ${record.attachments.size} photo${if (record.attachments.size == 1) "" else "s"}",
                            style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

private fun statusLabel(record: HealthRecord): Pair<String, Boolean>? {
    if (!record.type.hasStatus) return null
    val ongoing = record.status != HealthStatus.RESOLVED
    return when (record.type) {
        HealthRecordType.ILLNESS -> (if (ongoing) "Ongoing" else "Recovered") to ongoing
        else -> (if (ongoing) "Taking" else "Finished") to ongoing
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HealthRecordDetailSheet(
    record: HealthRecord,
    isSaving: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onAddPhoto: (Uri) -> Unit,
    onDeletePhoto: (HealthAttachment) -> Unit,
    loadPhotoUrl: suspend (HealthAttachment) -> String?
) {
    val colors = MaterialTheme.colorScheme
    var viewing by remember { mutableStateOf<HealthAttachment?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let(onAddPhoto)
    }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surface) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(record.type.icon(), contentDescription = null, tint = colors.primary)
                Text(record.type.label, modifier = Modifier.weight(1f).padding(start = 8.dp),
                    style = MaterialTheme.typography.labelLarge, color = colors.primary)
                IconButton(onClick = onEdit, enabled = !isSaving) { Icon(Icons.Rounded.Edit, contentDescription = "Edit") }
                IconButton(onClick = onDelete, enabled = !isSaving) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = colors.error)
                }
            }
            Text(record.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            DetailRow(if (record.type.hasStatus) "Started" else "Date", record.date.format(PassportDateFormat))
            statusLabel(record)?.let { (text, _) ->
                DetailRow("Status", text + (record.resolvedOn?.let { " · ${it.format(PassportDateFormat)}" } ?: ""))
            }
            record.endsOn?.let { DetailRow("Planned end", it.format(PassportDateFormat)) }
            record.nextDueOn?.let { DetailRow("Next checkup", it.format(PassportDateFormat)) }
            record.clinic?.let { DetailRow("Clinic", it) }
            record.veterinarian?.let { DetailRow("Veterinarian", it) }
            if (record.notes.isNotBlank()) {
                PassportSectionLabel(when (record.type) {
                    HealthRecordType.MEDICATION -> "Instructions from your vet"
                    HealthRecordType.LAB_RESULT -> "Results"
                    else -> "Notes"
                })
                Text(record.notes, style = MaterialTheme.typography.bodyMedium)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                PassportSectionLabel("Photos", Modifier.weight(1f))
                TextButton(enabled = !isSaving, onClick = {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }) {
                    Icon(Icons.Rounded.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("  Add photo")
                }
            }
            if (record.attachments.isEmpty()) {
                PassportHint("Add a photo of the lab result, prescription or vet note. Photos stay private to you.")
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(record.attachments, key = { it.id }) { attachment ->
                        AttachmentThumbnail(attachment, loadPhotoUrl, onOpen = { viewing = attachment },
                            onDelete = { onDeletePhoto(attachment) }, enabled = !isSaving)
                    }
                }
            }
            if (isSaving) Text("Saving…", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            errorMessage?.let { Text(it, color = colors.error, style = MaterialTheme.typography.bodySmall) }
        }
    }
    viewing?.let { attachment -> PhotoViewer(attachment, loadPhotoUrl) { viewing = null } }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, modifier = Modifier.width(110.dp), style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun AttachmentThumbnail(
    attachment: HealthAttachment,
    loadPhotoUrl: suspend (HealthAttachment) -> String?,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
    enabled: Boolean
) {
    var url by remember(attachment.id) { mutableStateOf<String?>(null) }
    LaunchedEffect(attachment.id) { url = loadPhotoUrl(attachment) }
    Box(Modifier.size(96.dp)) {
        Surface(onClick = onOpen, shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxSize()) {
            if (url != null) {
                AsyncImage(model = url, contentDescription = "Record photo", contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize())
            } else {
                Box(contentAlignment = Alignment.Center) { CircularProgressIndicator(Modifier.size(22.dp)) }
            }
        }
        Surface(onClick = onDelete, enabled = enabled, shape = CircleShape,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
            modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(26.dp)) {
            Icon(Icons.Rounded.Close, contentDescription = "Remove photo", modifier = Modifier.padding(4.dp))
        }
    }
}

@Composable
private fun PhotoViewer(attachment: HealthAttachment, loadPhotoUrl: suspend (HealthAttachment) -> String?, onClose: () -> Unit) {
    var url by remember(attachment.id) { mutableStateOf<String?>(null) }
    LaunchedEffect(attachment.id) { url = loadPhotoUrl(attachment) }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black)) {
            url?.let {
                AsyncImage(model = it, contentDescription = "Record photo", contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize())
            }
            IconButton(onClick = onClose, modifier = Modifier.align(Alignment.TopEnd).padding(16.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = "Close photo", tint = androidx.compose.ui.graphics.Color.White)
            }
        }
    }
}
