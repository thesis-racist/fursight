package com.thesis.fursight.feature.chatbot.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.core.model.Species

@Composable
internal fun SuggestedQuestions(selectedPets: List<Pet>, onChoose: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            "Suggested questions",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, bottom = 2.dp)
        )
        suggestedQuestions(selectedPets).forEach { question ->
            Surface(
                onClick = { onChoose(question) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = colors.surfaceContainerLow,
                border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        question,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = colors.primary
                    )
                }
            }
        }
    }
}

internal fun shouldShowSuggestedPrompts(
    aiSuggestionsEnabled: Boolean,
    hasSubmittedMessage: Boolean,
    inputBlank: Boolean
): Boolean = aiSuggestionsEnabled && !hasSubmittedMessage && inputBlank

internal fun suggestedQuestions(selectedPets: List<Pet>): List<String> = when (selectedPets.size) {
    0 -> listOf(
        "How can I build a healthy daily routine for a dog or cat?",
        "What warning signs mean I should contact a vet?",
        "How should I prepare for a veterinary visit?",
        "How can I keep pet care notes organized?"
    )
    1 -> {
        val pet = selectedPets.first()
        val name = pet.name.ifBlank { "my pet" }
        val species = if (pet.species == Species.CAT) "cat" else "dog"
        listOf(
            "Summarize $name's recent health logs",
            "What changes in $name's appetite or energy should I watch?",
            "What daily care is helpful for a $species?",
            "What should I ask the vet about $name?"
        )
    }
    else -> listOf(
        "Summarize recent health logs for my selected pets",
        "Which care changes should I follow up on?",
        "Help me plan a daily routine for my pets",
        "What warning signs should I watch for in my pets?"
    )
}
