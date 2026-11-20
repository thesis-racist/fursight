package com.thesis.fursight.feature.vets.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetScaffoldState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.CameraPositionState
import com.thesis.fursight.feature.vets.presentation.state.VetClinicUi

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PremiumVetMapContent(
    nearbyClinics: List<VetClinicUi>,
    userLocation: LatLng,
    selectedClinicId: String?,
    cameraPositionState: CameraPositionState,
    hasLocationPermission: Boolean,
    isLoading: Boolean,
    errorMessage: String?,
    radiusMeters: Int,
    onRadiusChange: (Int) -> Unit,
    onClinicSelected: (VetClinicUi) -> Unit,
    onDirections: ((VetClinicUi) -> Unit)?,
    onRecenter: () -> Unit,
    onRequestPermission: () -> Unit,
    onRetry: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var query by rememberSaveable { mutableStateOf("") }
    var showFilter by rememberSaveable { mutableStateOf(false) }
    var sortByName by rememberSaveable { mutableStateOf(false) }
    val visibleClinics = remember(nearbyClinics, query, sortByName) {
        nearbyClinics.filter { clinic ->
            query.isBlank() || clinic.name.contains(query.trim(), ignoreCase = true) ||
                clinic.address.contains(query.trim(), ignoreCase = true)
        }.let { clinics -> if (sortByName) clinics.sortedBy { it.name.lowercase() } else clinics }
    }
    val listState = rememberLazyListState()
    val sheetState = rememberBottomSheetScaffoldState()

    LaunchedEffect(selectedClinicId, visibleClinics) {
        val index = visibleClinics.indexOfFirst { it.id == selectedClinicId }
        if (index >= 0) {
            sheetState.bottomSheetState.expand()
            listState.animateScrollToItem(index)
        }
    }

    BottomSheetScaffold(
        scaffoldState = sheetState,
        sheetPeekHeight = 222.dp,
        sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        sheetContainerColor = colors.surface,
        sheetDragHandle = { BottomSheetDefaults.DragHandle() },
        sheetContent = {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(13.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Nearby clinics", style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold)
                        Text("Within ${radiusMeters / 1_000} km",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant)
                    }
                    Text(if (hasLocationPermission && !isLoading && errorMessage == null)
                        "${visibleClinics.size} result${if (visibleClinics.size == 1) "" else "s"}" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant)
                }
                when {
                    !hasLocationPermission -> VetStatusPanel(
                        "Use your location to find real clinics nearby.", "Use location", onRequestPermission)
                    isLoading -> Row(Modifier.fillMaxWidth().padding(vertical = 26.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(21.dp), strokeWidth = 2.dp)
                        Text("Finding clinics…", modifier = Modifier.padding(start = 12.dp),
                            color = colors.onSurfaceVariant)
                    }
                    errorMessage != null -> VetStatusPanel(errorMessage, "Try again", onRetry)
                    visibleClinics.isEmpty() -> VetStatusPanel(
                        if (query.isBlank()) "No clinics found in this area. Try a wider search."
                        else "No clinics match your search.", null, null)
                    else -> LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 160.dp, max = 420.dp),
                        verticalArrangement = Arrangement.spacedBy(11.dp)
                    ) {
                        items(visibleClinics, key = { it.id }) { clinic ->
                            PremiumVetClinicCard(
                                clinic = clinic, selected = selectedClinicId == clinic.id,
                                onClick = { onClinicSelected(clinic) },
                                onDirections = onDirections?.let { openDirections -> { openDirections(clinic) } }
                            )
                        }
                    }
                }
                Spacer(Modifier.size(9.dp))
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            SafeVetMap(userLocation = userLocation, nearbyClinics = visibleClinics,
                selectedClinicId = selectedClinicId,
                onClinicSelected = onClinicSelected,
                cameraPositionState = cameraPositionState,
                hasLocationPermission = hasLocationPermission)

            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                OutlinedTextField(
                    value = query, onValueChange = { query = it.take(80) },
                    placeholder = { Text("Search nearby clinics") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = if (query.isNotEmpty()) ({
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }) else null,
                    modifier = Modifier.weight(1f), singleLine = true,
                    shape = RoundedCornerShape(20.dp)
                )
                Surface(onClick = { showFilter = true },
                    shape = RoundedCornerShape(18.dp), color = colors.surface,
                    border = BorderStroke(1.dp, colors.outlineVariant), shadowElevation = 3.dp) {
                    Box(Modifier.size(54.dp), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Tune, contentDescription = "Clinic search filters",
                            tint = colors.primary)
                    }
                }
            }

            Surface(onClick = onRecenter,
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 18.dp, bottom = 240.dp),
                shape = CircleShape, color = colors.surface, shadowElevation = 7.dp) {
                Box(Modifier.size(53.dp), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.MyLocation, contentDescription = "Recenter on my location")
                }
            }
        }
    }

    if (showFilter) {
        ModalBottomSheet(onDismissRequest = { showFilter = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = colors.surface) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Search filters", style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold)
                Text("Distance", color = colors.onSurfaceVariant)
                listOf(2_000, 5_000, 10_000, 20_000).forEach { radius ->
                    FilterChoice("Within ${radius / 1_000} km", radiusMeters == radius) {
                        onRadiusChange(radius)
                        showFilter = false
                    }
                }
                Text("Order", color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp))
                FilterChoice("Nearest first", !sortByName) {
                    sortByName = false; showFilter = false
                }
                FilterChoice("Name A–Z", sortByName) {
                    sortByName = true; showFilter = false
                }
                Spacer(Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun VetStatusPanel(message: String, action: String?, onAction: (() -> Unit)?) {
    val colors = MaterialTheme.colorScheme
    Surface(shape = RoundedCornerShape(17.dp),
        color = colors.surfaceVariant.copy(alpha = 0.56f)) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(message, modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            if (action != null && onAction != null) {
                Button(onClick = onAction, modifier = Modifier.padding(start = 8.dp)) { Text(action) }
            }
        }
    }
}

@Composable
private fun FilterChoice(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(onClick = onClick, shape = RoundedCornerShape(14.dp),
        color = if (selected) colors.primary.copy(alpha = 0.12f) else colors.surface) {
        Text(label, modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 13.dp),
            color = if (selected) colors.primary else colors.onSurface,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
    }
}
