package com.thesis.fursight.feature.vets.presentation.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.thesis.fursight.feature.vets.presentation.state.VetClinicUi

@Composable
internal fun PremiumVetClinicCard(
    clinic: VetClinicUi,
    selected: Boolean,
    onClick: () -> Unit,
    onDirections: (() -> Unit)?
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth().animateContentSize(tween(190)),
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        border = BorderStroke(1.dp,
            if (selected) colors.primary.copy(alpha = 0.45f)
            else colors.outlineVariant.copy(alpha = 0.5f)),
        shadowElevation = if (selected) 5.dp else 2.dp
    ) {
        Column(Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(onClick = onClick, shape = RoundedCornerShape(15.dp), color = colors.surface) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(68.dp).background(Brush.linearGradient(listOf(
                        colors.primary.copy(alpha = 0.28f), colors.primary.copy(alpha = 0.08f)
                    ))), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.LocalHospital, contentDescription = null,
                            tint = colors.primary, modifier = Modifier.size(31.dp))
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(clinic.name, style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold, maxLines = 2,
                            overflow = TextOverflow.Ellipsis)
                        Text(clinic.address, style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant, maxLines = 1,
                            overflow = TextOverflow.Ellipsis)
                        Text(clinic.distanceLabel, style = MaterialTheme.typography.labelMedium,
                            color = colors.primary, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            if (onDirections != null) {
                Button(onClick = onDirections,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(13.dp)) {
                    Icon(Icons.Rounded.NearMe, contentDescription = null,
                        modifier = Modifier.size(18.dp))
                    Text("Get directions", modifier = Modifier.padding(start = 7.dp),
                        fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
