package com.thesis.fursight.feature.notifications.presentation.state

import com.thesis.fursight.feature.notifications.domain.model.AppNotification
import com.thesis.fursight.feature.notifications.domain.model.NotificationKind
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** The owner's care streak as the inbox shows it; computed by the root from pets and logs. */
data class InboxStreak(
    val days: Int,
    /** Names of pets that still need checks today for the streak to count. Empty once today counts. */
    val petsLeftToday: List<String>,
    val firstPetLeftId: String? = null
) {
    val todayCounts: Boolean get() = petsLeftToday.isEmpty()
}

enum class InboxFilter(val label: String) {
    ALL("All"),
    UNREAD("Unread"),
    CARE("Care"),
    ACCOUNT("Account");

    fun matches(notification: AppNotification): Boolean = when (this) {
        ALL -> true
        UNREAD -> !notification.isRead
        CARE -> notification.kind in CARE_KINDS
        ACCOUNT -> notification.kind == NotificationKind.ACCOUNT || notification.kind == NotificationKind.OTHER
    }
}

private val CARE_KINDS = setOf(NotificationKind.STREAK, NotificationKind.DAILY_CHECK, NotificationKind.CARE_DATE)

/** One row of the inbox: a single notification, or several daily check-ins sent together. */
sealed interface InboxEntry {
    val key: String
    val items: List<AppNotification>
    val isRead: Boolean get() = items.all { it.isRead }

    data class Single(val notification: AppNotification) : InboxEntry {
        override val key: String get() = notification.id
        override val items: List<AppNotification> get() = listOf(notification)
    }

    /** Daily check-ins the server created in one run, one per pet. */
    data class Bundle(override val items: List<AppNotification>) : InboxEntry {
        override val key: String get() = "bundle-" + items.first().id
    }
}

data class InboxGroup(val title: String, val entries: List<InboxEntry>) {
    val items: List<AppNotification> get() = entries.flatMap { it.items }
}

/** Check-ins created within this window of each other belong to the same reminder run. */
private const val BUNDLE_WINDOW_MINUTES = 30L
internal const val BUNDLE_MIN_SIZE = 3

/**
 * Bundles ordinary daily check-ins created in the same run (one per pet) into one row when
 * there are at least [BUNDLE_MIN_SIZE]. Streak, care-date and account notices always stay
 * single so they keep their own place. Input is newest first; order is kept.
 */
internal fun bundleCheckIns(items: List<AppNotification>): List<InboxEntry> {
    val entries = mutableListOf<InboxEntry>()
    var run = mutableListOf<AppNotification>()
    fun flush() {
        if (run.size >= BUNDLE_MIN_SIZE) entries += InboxEntry.Bundle(run)
        else run.forEach { entries += InboxEntry.Single(it) }
        run = mutableListOf()
    }
    items.forEach { item ->
        if (item.kind != NotificationKind.DAILY_CHECK) {
            flush()
            entries += InboxEntry.Single(item)
            return@forEach
        }
        val anchor = run.firstOrNull()?.let { parseCreatedAt(it.createdAt) }
        val at = parseCreatedAt(item.createdAt)
        val sameRun = anchor != null && at != null &&
            Duration.between(at, anchor).abs().toMinutes() <= BUNDLE_WINDOW_MINUTES
        if (!sameRun) flush()
        run += item
    }
    flush()
    return entries
}

/** Server timestamps arrive as `...Z` or `...+00:00`; Instant.parse alone rejects the latter. */
internal fun parseCreatedAt(value: String): Instant? =
    runCatching { OffsetDateTime.parse(value).toInstant() }.getOrNull()
        ?: runCatching { Instant.parse(value) }.getOrNull()

/** Filters, then groups newest first into Today, Yesterday, This week and Earlier. Empty groups are left out. */
internal fun groupNotifications(
    items: List<AppNotification>,
    filter: InboxFilter,
    today: LocalDate,
    zone: ZoneId
): List<InboxGroup> {
    val sorted = items.filter(filter::matches)
        .sortedByDescending { parseCreatedAt(it.createdAt) ?: Instant.EPOCH }
    val buckets = linkedMapOf<String, MutableList<AppNotification>>(
        "Today" to mutableListOf(),
        "Yesterday" to mutableListOf(),
        "This week" to mutableListOf(),
        "Earlier" to mutableListOf()
    )
    sorted.forEach { item ->
        val day = parseCreatedAt(item.createdAt)?.atZone(zone)?.toLocalDate()
        val key = when {
            day == null -> "Earlier"
            !day.isBefore(today) -> "Today"
            day == today.minusDays(1) -> "Yesterday"
            day.isAfter(today.minusDays(7)) -> "This week"
            else -> "Earlier"
        }
        buckets.getValue(key).add(item)
    }
    return buckets.filterValues { it.isNotEmpty() }.map { (title, list) -> InboxGroup(title, bundleCheckIns(list)) }
}

/** "Just now", "5m", "3h", then the clock time yesterday, then a short date. */
internal fun relativeTime(createdAt: String, now: Instant, zone: ZoneId): String {
    val instant = parseCreatedAt(createdAt) ?: return ""
    val elapsed = Duration.between(instant, now)
    val day = instant.atZone(zone).toLocalDate()
    val today = now.atZone(zone).toLocalDate()
    return when {
        elapsed.toMinutes() < 1 -> "Just now"
        elapsed.toMinutes() < 60 -> "${elapsed.toMinutes()}m"
        day == today -> "${elapsed.toHours()}h"
        day == today.minusDays(1) -> "Yesterday · " + TIME.format(instant.atZone(zone))
        day.year == today.year -> DAY.format(instant.atZone(zone))
        else -> DAY_YEAR.format(instant.atZone(zone))
    }
}

/** "Kobe, Leo and Snowie" or "Kobe, Leo and 4 more". */
internal fun bundleNames(names: List<String>): String = namesList(names).takeIf { names.isNotEmpty() } ?: "Your pets"

/** The line under the streak flame. */
internal fun streakHeadline(streak: InboxStreak): String = when {
    streak.days == 0 && streak.todayCounts -> "Day 1 of your care streak 🔥"
    streak.days == 0 -> "Start a care streak today"
    streak.todayCounts -> "${streak.days}-day care streak 🔥"
    else -> "Don't forget your care streak 🔥"
}

internal fun streakDetail(streak: InboxStreak): String = when {
    streak.todayCounts -> "Today counts. Come back tomorrow to keep it going."
    streak.days == 0 -> "Log 2 of 3 daily checks for ${namesList(streak.petsLeftToday)} to begin."
    else -> "You're on ${streak.days} day${if (streak.days == 1) "" else "s"}. " +
        "Log 2 of 3 daily checks for ${namesList(streak.petsLeftToday)} today to keep it."
}

private fun namesList(names: List<String>): String = when (names.size) {
    0 -> "your pets"
    1 -> names[0]
    2 -> "${names[0]} and ${names[1]}"
    3 -> "${names[0]}, ${names[1]} and ${names[2]}"
    else -> "${names[0]}, ${names[1]} and ${names.size - 2} more"
}

private val TIME = DateTimeFormatter.ofPattern("h:mm a")
private val DAY = DateTimeFormatter.ofPattern("MMM d")
private val DAY_YEAR = DateTimeFormatter.ofPattern("MMM d, yyyy")

/**
 * Filter chip count. The inbox loads only the newest 100 notifications, so a count that
 * reaches the page size shows "99+" instead of pretending 100 is the real total.
 */
internal fun inboxCountLabel(count: Int): String = if (count > 99) "99+" else count.toString()
