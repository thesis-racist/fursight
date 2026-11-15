package com.thesis.fursight.feature.notifications.presentation.screen

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import com.thesis.fursight.feature.notifications.presentation.state.InboxEntry
import com.thesis.fursight.feature.notifications.presentation.state.bundleNames
import com.thesis.fursight.feature.notifications.presentation.state.inboxCountLabel
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.core.ui.theme.FursightTheme
import com.thesis.fursight.feature.notifications.domain.model.AppNotification
import com.thesis.fursight.feature.notifications.domain.model.NotificationKind
import com.thesis.fursight.feature.notifications.presentation.state.InboxFilter
import com.thesis.fursight.feature.notifications.presentation.state.InboxStreak
import com.thesis.fursight.feature.notifications.presentation.state.groupNotifications
import com.thesis.fursight.feature.notifications.presentation.state.relativeTime
import com.thesis.fursight.feature.notifications.presentation.state.streakDetail
import com.thesis.fursight.feature.notifications.presentation.state.streakHeadline
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    notifications: List<AppNotification>,
    isLoading: Boolean,
    error: String?,
    streak: InboxStreak?,
    pets: List<Pet>,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onOpen: (AppNotification) -> Unit,
    onDismiss: (ids: List<String>) -> Unit,
    onMarkRead: (ids: List<String>) -> Unit,
    onReadAll: () -> Unit,
    onKeepStreak: (petId: String) -> Unit
) {
    BackHandler(onBack = onBack)
    var filter by rememberSaveable { mutableStateOf(InboxFilter.ALL) }
    var expandedBundles by remember { mutableStateOf(setOf<String>()) }
    val zone = remember { ZoneId.systemDefault() }
    val today = LocalDate.now(zone)
    val now = Instant.now()
    val groups = remember(notifications, filter, today) { groupNotifications(notifications, filter, today, zone) }
    val unreadCount = notifications.count { !it.isRead }
    val petsById = remember(pets) { pets.associateBy { it.id } }

    Scaffold(
        topBar = {
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Notifications", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    Text(
                        when {
                            isLoading && notifications.isEmpty() -> "Loading…"
                            unreadCount >= 99 -> "99+ unread"
                            unreadCount > 0 -> "$unreadCount unread"
                            else -> "All caught up"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (unreadCount > 0) {
                    IconButton(onClick = onReadAll) {
                        Icon(Icons.Rounded.DoneAll, contentDescription = "Mark all as read")
                    }
                }
            }
        }
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = isLoading && notifications.isNotEmpty(),
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            if (isLoading && notifications.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                return@PullToRefreshBox
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (streak != null) item(key = "streak") {
                    StreakCard(streak, onKeepStreak)
                }
                item(key = "filters") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(InboxFilter.entries) { option ->
                            val count = notifications.count(option::matches)
                            FilterChip(
                                selected = filter == option,
                                onClick = { filter = option },
                                label = { Text(if (option == InboxFilter.ALL) option.label else "${option.label} · ${inboxCountLabel(count)}") }
                            )
                        }
                    }
                }
                if (error != null) item(key = "error") {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(error, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.error)
                        Button(onClick = onRefresh) { Text("Retry") }
                    }
                }
                if (groups.isEmpty() && error == null) item(key = "empty") {
                    EmptyInbox(filter)
                }
                groups.forEach { group ->
                    item(key = "header-${group.title}") {
                        Text(
                            group.title,
                            modifier = Modifier.padding(start = 20.dp, top = 10.dp, bottom = 2.dp),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    group.entries.forEach { entry ->
                        val expanded = entry is InboxEntry.Bundle && entry.key in expandedBundles
                        item(key = entry.key) {
                            SwipeToRemove(
                                onRemove = { onDismiss(entry.items.map { it.id }) },
                                modifier = Modifier.animateItem(fadeOutSpec = null)
                            ) {
                                when (entry) {
                                    is InboxEntry.Single -> NotificationCard(
                                        notification = entry.notification,
                                        pet = entry.notification.petId?.let(petsById::get),
                                        time = relativeTime(entry.notification.createdAt, now, zone),
                                        onOpen = onOpen
                                    )
                                    is InboxEntry.Bundle -> BundleCard(
                                        bundle = entry,
                                        pets = entry.items.mapNotNull { it.petId?.let(petsById::get) },
                                        time = relativeTime(entry.items.first().createdAt, now, zone),
                                        expanded = expanded,
                                        onToggle = {
                                            expandedBundles = if (expanded) expandedBundles - entry.key
                                            else expandedBundles + entry.key
                                            if (!expanded) onMarkRead(entry.items.map { it.id })
                                        }
                                    )
                                }
                            }
                        }
                        if (entry is InboxEntry.Bundle && expanded) {
                            items(entry.items, key = { "in-" + it.id }) { notification ->
                                SwipeToRemove(
                                    onRemove = { onDismiss(listOf(notification.id)) },
                                    modifier = Modifier.animateItem(fadeOutSpec = null).padding(start = 18.dp)
                                ) {
                                    NotificationCard(
                                        notification = notification,
                                        pet = notification.petId?.let(petsById::get),
                                        time = relativeTime(notification.createdAt, now, zone),
                                        onOpen = onOpen,
                                        compact = true
                                    )
                                }
                            }
                        }
                    }
                }
                if (groups.isNotEmpty()) item(key = "hint") {
                    Text(
                        "Swipe left to remove a notification.",
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun StreakCard(streak: InboxStreak, onKeepStreak: (String) -> Unit) {
    val accent = FursightTheme.colors
    val atStake = !streak.todayCounts
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(22.dp),
        color = if (atStake) accent.warningContainer else accent.successContainer
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier.size(54.dp).clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = if (streak.days > 0 || !atStake) accent.warning
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        streak.days.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            val onContainer = if (atStake) accent.onWarningContainer else accent.onSuccessContainer
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    streakHeadline(streak),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = onContainer
                )
                Text(streakDetail(streak), style = MaterialTheme.typography.bodySmall, color = onContainer)
                val petId = streak.firstPetLeftId
                if (atStake && petId != null) {
                    Spacer(Modifier.size(4.dp))
                    FilledTonalButton(
                        onClick = { onKeepStreak(petId) },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Rounded.Checklist, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Log daily checks")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeToRemove(
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val state = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) onRemove()
            value == SwipeToDismissBoxValue.EndToStart
        }
    )
    SwipeToDismissBox(
        state = state,
        modifier = modifier.padding(horizontal = 16.dp),
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            Box(
                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.errorContainer)
                    .padding(horizontal = 22.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = "Remove",
                    tint = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }
    ) {
        content()
    }
}

@Composable
private fun BundleCard(
    bundle: InboxEntry.Bundle,
    pets: List<Pet>,
    time: String,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val (accent, container) = kindColors(NotificationKind.DAILY_CHECK)
    val unread = !bundle.isRead
    val names = bundle.items.map { item -> pets.firstOrNull { it.id == item.petId }?.name ?: "a pet" }
    Surface(
        onClick = onToggle,
        modifier = Modifier.fillMaxWidth().semantics {
            contentDescription = "${if (unread) "Unread. " else ""}Daily check-ins for ${bundle.items.size} pets. " +
                if (expanded) "Collapse" else "Expand"
        },
        shape = RoundedCornerShape(18.dp),
        color = if (unread) colors.surfaceContainerHigh else colors.surface,
        border = if (unread) null else BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.6f))
    ) {
        Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StackedAvatars(pets.take(3), accent, container)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Daily check-ins · ${bundle.items.size} pets",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelMedium,
                        color = accent
                    )
                    Text(time, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    if (unread) {
                        Box(Modifier.padding(start = 6.dp).size(8.dp).clip(CircleShape).background(colors.primary))
                    }
                }
                Text(
                    "Daily check-in reminders 🐾",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (unread) FontWeight.SemiBold else FontWeight.Medium
                )
                Text(
                    // A reminder is a snapshot from when it was sent, so the copy never claims what is still missing.
                    "Sent for ${bundleNames(names)}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
                    Text(
                        if (expanded) "Hide pets" else "Show each pet",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.primary
                    )
                    Icon(
                        if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StackedAvatars(pets: List<Pet>, accent: Color, container: Color) {
    Box(modifier = Modifier.size(46.dp)) {
        if (pets.isEmpty()) {
            KindAvatar(NotificationKind.DAILY_CHECK, null, accent, container)
            return@Box
        }
        pets.reversed().forEachIndexed { reverseIndex, pet ->
            val index = pets.size - 1 - reverseIndex
            PetPhoto(
                pet,
                container,
                Modifier.padding(start = (index * 8).dp, top = (index * 4).dp).size(30.dp)
                    .clip(CircleShape).background(MaterialTheme.colorScheme.surface).padding(1.5.dp)
            )
        }
    }
}

@Composable
private fun PetPhoto(pet: Pet, container: Color, modifier: Modifier) {
    val photo = pet.imageUri?.takeIf { it.isNotBlank() }
    Box(modifier = modifier.clip(CircleShape).background(container), contentAlignment = Alignment.Center) {
        // The initial shows when there is no photo or while it loads.
        Text(pet.name.take(1).uppercase(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        if (photo != null) {
            AsyncImage(
                model = photo,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize().clip(CircleShape)
            )
        }
    }
}

@Composable
private fun NotificationCard(
    notification: AppNotification,
    pet: Pet?,
    time: String,
    onOpen: (AppNotification) -> Unit,
    compact: Boolean = false
) {
    val colors = MaterialTheme.colorScheme
    val kind = notification.kind
    val (accent, accentContainer) = kindColors(kind)
    val opens = kind != NotificationKind.ACCOUNT && kind != NotificationKind.OTHER
    Surface(
        onClick = { onOpen(notification) },
        modifier = Modifier.fillMaxWidth().semantics {
            contentDescription = buildString {
                if (!notification.isRead) append("Unread. ")
                append(kind.label).append(". ").append(notification.title).append(". ")
                append(notification.message).append(". ").append(time)
            }
        },
        shape = RoundedCornerShape(18.dp),
        color = if (notification.isRead) colors.surface else colors.surfaceContainerHigh,
        border = if (notification.isRead) BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.6f)) else null
    ) {
        Row(
            modifier = Modifier.padding(if (compact) 12.dp else 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            KindAvatar(kind, pet, accent, accentContainer)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        kind.label + (pet?.let { " · ${it.name}" } ?: ""),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelMedium,
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(time, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    if (!notification.isRead) {
                        Box(
                            Modifier.padding(start = 6.dp).size(8.dp).clip(CircleShape).background(colors.primary)
                        )
                    }
                }
                Text(
                    notification.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (notification.isRead) FontWeight.Medium else FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    notification.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = if (compact) 2 else 3,
                    overflow = TextOverflow.Ellipsis
                )
                if (opens) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
                        Text(
                            if (kind == NotificationKind.CARE_DATE) "Open in Calendar" else "Open pet profile",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.primary
                        )
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KindAvatar(kind: NotificationKind, pet: Pet?, accent: Color, container: Color) {
    Box(modifier = Modifier.size(46.dp)) {
        if (pet != null) {
            PetPhoto(pet, container, Modifier.size(44.dp))
            // The kind sits on the photo as a small badge.
            Box(
                modifier = Modifier.align(Alignment.BottomEnd).size(20.dp).clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface).padding(2.dp).clip(CircleShape)
                    .background(container),
                contentAlignment = Alignment.Center
            ) {
                Icon(kindIcon(kind), contentDescription = null, tint = accent, modifier = Modifier.size(12.dp))
            }
        } else {
            Box(
                modifier = Modifier.size(44.dp).clip(CircleShape).background(container),
                contentAlignment = Alignment.Center
            ) {
                Icon(kindIcon(kind), contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            }
        }
    }
}

@Composable
private fun EmptyInbox(filter: InboxFilter) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 40.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier.size(64.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.NotificationsNone, contentDescription = null, modifier = Modifier.size(30.dp))
        }
        Text(
            when (filter) {
                InboxFilter.UNREAD -> "No unread notifications"
                InboxFilter.CARE -> "No care reminders"
                InboxFilter.ACCOUNT -> "No account updates"
                InboxFilter.ALL -> "You're all caught up"
            },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            "Daily check-ins, care dates and account updates will appear here.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

private fun kindIcon(kind: NotificationKind): ImageVector = when (kind) {
    NotificationKind.STREAK -> Icons.Rounded.LocalFireDepartment
    NotificationKind.DAILY_CHECK -> Icons.Rounded.Checklist
    NotificationKind.CARE_DATE -> Icons.Rounded.CalendarMonth
    NotificationKind.ACCOUNT -> Icons.Rounded.Shield
    NotificationKind.OTHER -> Icons.Rounded.NotificationsNone
}

/** Streak amber, check-ins green, care dates blue; account and other updates use the brand colour. */
@Composable
private fun kindColors(kind: NotificationKind): Pair<Color, Color> {
    val accent = FursightTheme.colors
    val colors = MaterialTheme.colorScheme
    return when (kind) {
        NotificationKind.STREAK -> accent.warning to accent.warningContainer
        NotificationKind.DAILY_CHECK -> accent.success to accent.successContainer
        NotificationKind.CARE_DATE -> accent.info to accent.infoContainer
        NotificationKind.ACCOUNT, NotificationKind.OTHER -> colors.primary to colors.primaryContainer
    }
}
