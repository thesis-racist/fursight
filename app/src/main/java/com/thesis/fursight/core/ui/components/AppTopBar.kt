package com.thesis.fursight.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.thesis.fursight.core.ui.theme.FursightTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

@Composable
fun AppTopBar(
    title: String,
    isHome: Boolean,
    displayName: String?,
    avatarUrl: String?,
    notificationCount: Int,
    onNotificationsClick: () -> Unit,
    onProfileClick: () -> Unit,
    streakDays: Int? = null
) {
    val colors = MaterialTheme.colorScheme
    val firstName = displayName?.trim()?.substringBefore(' ')?.takeIf { it.isNotBlank() }
    Surface(modifier = Modifier.fillMaxWidth(), color = colors.background.copy(alpha = 0.98f)) {
        Row(
            modifier = Modifier.fillMaxWidth().statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isHome) {
                Surface(
                    onClick = onProfileClick,
                    modifier = Modifier.size(44.dp),
                    shape = CircleShape,
                    color = colors.surfaceVariant
                ) {
                    if (avatarUrl.isNullOrBlank()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Person, contentDescription = "Open profile")
                        }
                    } else {
                        AsyncImage(
                            model = avatarUrl,
                            contentDescription = "Open profile",
                            modifier = Modifier.fillMaxSize().clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    }
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isHome) "Hi, ${firstName ?: "there"}!" else title,
                    color = colors.onBackground,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isHome) {
                    Text(
                        "Good to see you",
                        color = colors.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            if (isHome && streakDays != null) {
                StreakChip(streakDays)
            }
            TopBarIconButton(
                icon = Icons.Rounded.NotificationsNone,
                contentDescription = "Notifications",
                badgeCount = notificationCount,
                onClick = onNotificationsClick
            )
        }
    }
}

/** Days in a row with the daily checks done. Zero shows a cool, outlined flame instead of hiding. */
@Composable
private fun StreakChip(days: Int) {
    val colors = MaterialTheme.colorScheme
    val active = days > 0
    Surface(
        shape = RoundedCornerShape(50),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant),
        modifier = Modifier.semantics {
            contentDescription = if (active) "Care streak: $days day${if (days == 1) "" else "s"}"
            else "No care streak yet"
        }
    ) {
        Row(
            modifier = Modifier.padding(start = 8.dp, end = 11.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                Icons.Rounded.LocalFireDepartment,
                contentDescription = null,
                tint = if (active) FursightTheme.colors.warning else colors.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(19.dp)
            )
            // A bare "0" reads as failure; an empty streak invites the first day instead.
            Text(if (active) days.toString() else "Start", style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (active) colors.onSurface else colors.onSurfaceVariant)
        }
    }
}
