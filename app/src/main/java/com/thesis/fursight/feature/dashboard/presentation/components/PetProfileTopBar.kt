package com.thesis.fursight.feature.dashboard.presentation.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Vaccines
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.thesis.fursight.feature.dashboard.presentation.state.careBand

/**
 * Back button on the left; the pet's Care Score trophy on the right. Once the hero photo has
 * scrolled away ([solid]), the bar gains a surface and the pet's name so content never runs
 * underneath floating buttons.
 */
@Composable
internal fun PetProfileTopBar(
    onBack: () -> Unit,
    careScore: Int?,
    onCareScoreClick: () -> Unit,
    title: String? = null,
    solid: Boolean = false
) {
    val colors = MaterialTheme.colorScheme
    val backdrop by animateFloatAsState(if (solid) 1f else 0f, tween(200), label = "Profile top bar")
    Row(
        modifier = Modifier.fillMaxWidth()
            .shadow((4 * backdrop).dp)
            .background(colors.surface.copy(alpha = backdrop))
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            onClick = onBack,
            shape = RoundedCornerShape(50),
            color = colors.surface.copy(alpha = 0.94f),
            shadowElevation = 4.dp
        ) {
            Icon(
                Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back to Home",
                modifier = Modifier.padding(12.dp)
            )
        }
        Text(
            title.orEmpty(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).alpha(backdrop)
        )
        careScore?.let { score ->
            val band = careBand(score)
            Surface(
                onClick = onCareScoreClick,
                shape = RoundedCornerShape(50),
                color = colors.surface.copy(alpha = 0.94f),
                shadowElevation = 4.dp,
                modifier = Modifier.semantics {
                    contentDescription = "Care Score $score, ${band.label}. Show details"
                }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = careBandColor(band),
                        modifier = Modifier.size(20.dp))
                    Text(score.toString(), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/** Passport, care dates and AI help as round icon buttons under the Wellness card. */
@Composable
internal fun PetProfileActionRow(
    onOpenPassport: () -> Unit,
    onOpenCareDates: () -> Unit,
    onAskAi: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        ProfileAction(Icons.Rounded.Vaccines, "Passport", onOpenPassport)
        ProfileAction(Icons.Rounded.CalendarMonth, "Care dates", onOpenCareDates)
        ProfileAction(Icons.Rounded.AutoAwesome, "Ask AI", onAskAi)
    }
}

@Composable
private fun ProfileAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = colors.surface.copy(alpha = 0f),
        modifier = Modifier.semantics { role = Role.Button }
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(shape = RoundedCornerShape(50), color = colors.primaryContainer) {
                Icon(icon, contentDescription = null, tint = colors.onPrimaryContainer,
                    modifier = Modifier.padding(13.dp).size(24.dp))
            }
            Text(label, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
        }
    }
}
