package com.thesis.fursight.feature.chatbot.presentation.state

import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.feature.chatbot.domain.model.ChatConversation
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/** What the history list is narrowed to: everything, general questions, or one pet. */
internal sealed interface ChatHistoryFilter {
    data object All : ChatHistoryFilter
    data object General : ChatHistoryFilter
    data class ForPet(val petId: String) : ChatHistoryFilter
}

/** A filter chip with how many conversations it would show. */
internal data class ChatHistoryFilterOption(
    val filter: ChatHistoryFilter,
    val label: String,
    val count: Int,
    val pet: Pet? = null
)

internal data class ChatHistoryGroup(val title: String, val conversations: List<ChatConversation>)

/**
 * Supabase returns timestamps with an offset ("2026-11-11T07:19:02.1+00:00"), which
 * Instant.parse rejects on Android; OffsetDateTime reads both that and the "Z" form.
 */
internal fun conversationTime(value: String, zone: ZoneId): ZonedDateTime? =
    runCatching { OffsetDateTime.parse(value).atZoneSameInstant(zone) }.getOrNull()

/**
 * All, then General (when any conversation had no pet), then one chip per pet that appears
 * in the history, most-discussed first. Pets with no conversations get no chip.
 */
internal fun chatHistoryFilterOptions(
    conversations: List<ChatConversation>,
    pets: List<Pet>
): List<ChatHistoryFilterOption> {
    val general = conversations.count { it.petIds.isEmpty() }
    val petOptions = pets
        .map { pet -> pet to conversations.count { pet.id in it.petIds } }
        .filter { it.second > 0 }
        .sortedWith(compareByDescending<Pair<Pet, Int>> { it.second }.thenBy { it.first.name.lowercase() })
        .map { (pet, count) -> ChatHistoryFilterOption(ChatHistoryFilter.ForPet(pet.id), pet.name, count, pet) }
    return buildList {
        add(ChatHistoryFilterOption(ChatHistoryFilter.All, "All", conversations.size))
        if (general > 0) add(ChatHistoryFilterOption(ChatHistoryFilter.General, "General", general))
        addAll(petOptions)
    }
}

/**
 * Applies the chip and the search. Search matches the title, the latest reply and the
 * names of the pets in the conversation, so "maya" finds every chat about Maya.
 */
internal fun filterConversations(
    conversations: List<ChatConversation>,
    filter: ChatHistoryFilter,
    query: String,
    petNamesById: Map<String, String>
): List<ChatConversation> {
    val term = query.trim()
    return conversations.filter { conversation ->
        val matchesFilter = when (filter) {
            ChatHistoryFilter.All -> true
            ChatHistoryFilter.General -> conversation.petIds.isEmpty()
            is ChatHistoryFilter.ForPet -> filter.petId in conversation.petIds
        }
        val matchesQuery = term.isEmpty() ||
            conversation.title.contains(term, ignoreCase = true) ||
            conversation.preview?.contains(term, ignoreCase = true) == true ||
            conversation.petIds.any { petNamesById[it]?.contains(term, ignoreCase = true) == true }
        matchesFilter && matchesQuery
    }
}

/**
 * Newest first, grouped as Today, Yesterday, Previous 7 days, then one group per month
 * ("October 2026"). A conversation with an unreadable time goes to "Older".
 */
internal fun groupConversations(
    conversations: List<ChatConversation>,
    today: LocalDate,
    zone: ZoneId,
    locale: Locale = Locale.getDefault()
): List<ChatHistoryGroup> {
    val dated = conversations
        .map { it to conversationTime(it.lastMessageAt, zone) }
        .sortedByDescending { it.second }
    val groups = linkedMapOf<String, MutableList<ChatConversation>>()
    dated.forEach { (conversation, time) ->
        val date = time?.toLocalDate()
        val title = when {
            date == null -> "Older"
            date == today -> "Today"
            date == today.minusDays(1) -> "Yesterday"
            !date.isBefore(today.minusDays(7)) -> "Previous 7 days"
            else -> date.month.getDisplayName(TextStyle.FULL, locale) + " " + date.year
        }
        groups.getOrPut(title) { mutableListOf() } += conversation
    }
    return groups.map { (title, items) -> ChatHistoryGroup(title, items) }
}

/** Time for today, weekday within a week, then "Oct 21" (with the year when it differs). */
internal fun conversationTimeLabel(
    value: String,
    today: LocalDate,
    zone: ZoneId,
    locale: Locale = Locale.getDefault()
): String {
    val time = conversationTime(value, zone) ?: return ""
    val date = time.toLocalDate()
    val pattern = when {
        date == today -> "h:mm a"
        date == today.minusDays(1) -> return "Yesterday"
        !date.isBefore(today.minusDays(7)) -> "EEE"
        date.year == today.year -> "MMM d"
        else -> "MMM d, yyyy"
    }
    return time.format(DateTimeFormatter.ofPattern(pattern, locale))
}

/** "Maya", "Maya & Snowie", "Maya, Snowie +2"; null for a general conversation. */
internal fun conversationPetLabel(petIds: List<String>, petNamesById: Map<String, String>): String? {
    val names = petIds.mapNotNull { petNamesById[it] }
    return when {
        names.isEmpty() -> null
        names.size == 1 -> names.first()
        names.size == 2 -> "${names[0]} & ${names[1]}"
        else -> "${names[0]}, ${names[1]} +${names.size - 2}"
    }
}
