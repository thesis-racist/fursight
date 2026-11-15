package com.thesis.fursight.feature.dashboard.presentation.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Vaccines
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.thesis.fursight.core.model.LogType
import com.thesis.fursight.feature.dashboard.presentation.state.ProfileQuickLogType

@Composable
internal fun PetLogUpdateDock(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.985f else 1f,
        animationSpec = tween(140),
        label = "Log update press"
    )
    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = modifier.fillMaxWidth().graphicsLayer {
            scaleX = scale
            scaleY = scale
        },
        shape = RoundedCornerShape(25.dp),
        color = colors.primary,
        shadowElevation = 9.dp
    ) {
        Row(
            modifier = Modifier.background(
                Brush.horizontalGradient(
                    listOf(colors.primary, colors.secondary, colors.primary)
                )
            ).padding(horizontal = 13.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.72f))
            ) {
                Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Add, contentDescription = null,
                        tint = colors.onPrimary, modifier = Modifier.size(28.dp))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Log an update", style = MaterialTheme.typography.titleMedium,
                    color = colors.onPrimary, fontWeight = FontWeight.Bold)
                Text("Appetite · Stool · Energy · Weight · Care",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onPrimary.copy(alpha = 0.9f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.Rounded.ExpandLess, contentDescription = null, tint = colors.onPrimary)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PetLogUpdateSheet(
    petName: String,
    suggestedType: LogType?,
    onDismiss: () -> Unit,
    onCategorySelected: (ProfileQuickLogType) -> Unit,
    missingChecks: Int = 0
) {
    val colors = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 28.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier.size(width = 38.dp, height = 5.dp)
                    .align(Alignment.CenterHorizontally)
                    .background(colors.outlineVariant, CircleShape)
            )
            Row(verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Log an update", style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold)
                    Text("What would you like to track for $petName?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close log options")
                }
            }
            if (missingChecks > 0) {
                LogCategoryTile(
                    title = "Daily check",
                    subtitle = if (missingChecks == 3) "Appetite, stool and energy in one go"
                        else "$missingChecks check${if (missingChecks == 1) "" else "s"} left for today",
                    icon = Icons.Rounded.Checklist,
                    accent = colors.primary,
                    suggested = suggestedType == null,
                    onClick = { onCategorySelected(ProfileQuickLogType.DailyCheck) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LogCategoryTile(
                    title = "Appetite", subtitle = "Meals & intake", icon = Icons.Rounded.Restaurant,
                    accent = colors.primary, suggested = suggestedType == LogType.APPETITE,
                    onClick = { onCategorySelected(ProfileQuickLogType.Appetite) },
                    modifier = Modifier.weight(1f)
                )
                LogCategoryTile(
                    title = "Stool", subtitle = "Condition & changes", icon = Icons.Rounded.Pets,
                    accent = colors.secondary, suggested = suggestedType == LogType.STOOL,
                    onClick = { onCategorySelected(ProfileQuickLogType.Stool) },
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LogCategoryTile(
                    title = "Energy", subtitle = "Mood & activity", icon = Icons.Rounded.Bolt,
                    accent = colors.tertiary, suggested = suggestedType == LogType.ENERGY,
                    onClick = { onCategorySelected(ProfileQuickLogType.Energy) },
                    modifier = Modifier.weight(1f)
                )
                LogCategoryTile(
                    title = "Weight", subtitle = "Current weight", icon = Icons.Rounded.MonitorWeight,
                    accent = colors.primary, suggested = false,
                    onClick = { onCategorySelected(ProfileQuickLogType.Weight) },
                    modifier = Modifier.weight(1f)
                )
            }
            LogCategoryTile(
                title = "Vaccines & deworming", subtitle = "Open care passport",
                icon = Icons.Rounded.Vaccines, accent = colors.tertiary,
                suggested = suggestedType == LogType.VACCINE || suggestedType == LogType.DEWORM,
                onClick = { onCategorySelected(ProfileQuickLogType.VaccineDeworm) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun LogCategoryTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    suggested: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 114.dp),
        shape = RoundedCornerShape(20.dp),
        color = colors.surfaceContainerLowest,
        border = BorderStroke(1.dp, accent.copy(alpha = if (suggested) 0.62f else 0.16f)),
        shadowElevation = if (suggested) 3.dp else 1.dp
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Surface(shape = CircleShape, color = accent.copy(alpha = 0.12f)) {
                Icon(icon, contentDescription = null, tint = accent,
                    modifier = Modifier.padding(8.dp).size(23.dp))
            }
            Text(title, style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (suggested) {
                Text("Ready for your care", style = MaterialTheme.typography.labelSmall,
                    color = accent, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
