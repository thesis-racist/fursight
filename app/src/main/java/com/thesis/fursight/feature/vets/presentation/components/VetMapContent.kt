package com.thesis.fursight.feature.vets.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.CameraPositionState
import com.thesis.fursight.feature.vets.presentation.state.VetClinicUi
import com.thesis.fursight.feature.vets.presentation.viewmodel.VetsUiState

@Composable
internal fun VetMapContent(
    nearbyClinics: List<VetClinicUi>,
    userLocation: LatLng,
    selectedClinic: VetClinicUi?,
    cameraPositionState: CameraPositionState,
    hasLocationPermission: Boolean,
    uiState: VetsUiState,
    onClinicSelected: (VetClinicUi) -> Unit,
    onRecenter: () -> Unit,
    onRetry: () -> Unit
) {
    val colors = MaterialTheme.colorScheme

    Box(modifier = Modifier.fillMaxSize()) {
        SafeVetMap(
            userLocation = userLocation,
            nearbyClinics = nearbyClinics,
            cameraPositionState = cameraPositionState,
            hasLocationPermission = hasLocationPermission,
            onClinicSelected = onClinicSelected
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(16.dp)
        ) {
            VetMapTopCard(clinicCount = nearbyClinics.size)
        }

        Surface(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 16.dp, bottom = 96.dp),
            shape = CircleShape,
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outline),
            shadowElevation = 8.dp
        ) {
            FilledTonalIconButton(
                onClick = onRecenter,
                modifier = Modifier.size(52.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.MyLocation,
                    contentDescription = "Recenter map"
                )
            }
        }

        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding(),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outline),
            shadowElevation = 12.dp
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Nearby Vet Clinics",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Tap a clinic to inspect it on the map",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }

                    TextButton(onClick = onRecenter) {
                        Text("Near me")
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Clinic list area: height is fixed so the panel doesn't resize
                // between loading, error, empty, and populated states.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    contentAlignment = Alignment.Center
                ) {
                    when (uiState) {
                        is VetsUiState.Loading -> {
                            CircularProgressIndicator(
                                modifier = Modifier.size(36.dp),
                                color = colors.primary
                            )
                        }

                        is VetsUiState.Error -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = uiState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                TextButton(onClick = onRetry) {
                                    Text("Retry")
                                }
                            }
                        }

                        is VetsUiState.Success -> {
                            if (uiState.clinics.isEmpty()) {
                                Text(
                                    text = "No vet clinics found nearby.\nTry expanding your search area.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            } else {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    items(
                                        items = uiState.clinics,
                                        key = { clinic -> clinic.id }
                                    ) { clinic ->
                                        VetClinicCard(
                                            clinic = clinic,
                                            selected = selectedClinic?.id == clinic.id,
                                            onClick = { onClinicSelected(clinic) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}