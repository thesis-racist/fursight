package com.thesis.fursight.feature.chatbot.presentation.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilledTonalIconButton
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
import com.thesis.fursight.feature.chatbot.presentation.state.QuickScope

@Composable
internal fun PremiumFocusCard(
    pets: List<Pet>,
    selectedPetIds: Set<String>,
    quickScope: QuickScope,
    onScopeSelected: (QuickScope) -> Unit,
    onClear: () -> Unit,
    onOpenPicker: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val selectedPets = pets.filter { it.id in selectedPetIds }

    val focusLabel = when {
        selectedPets.isEmpty() -> "General"
        selectedPets.size == 1 -> selectedPets.first().name
        selectedPets.size <= 3 -> selectedPets.joinToString { it.name }
        else -> "${selectedPets.take(2).joinToString { it.name }} +${selectedPets.size - 2}"
    }

    AnimatedVisibility(
        visible = true,
        enter = fadeIn(animationSpec = tween(220)) + expandVertically(animationSpec = tween(260)),
        exit = fadeOut(animationSpec = tween(180)) + shrinkVertically(animationSpec = tween(220))
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(),
            shape = RoundedCornerShape(26.dp),
            color = colors.surface.copy(alpha = 0.96f),
            tonalElevation = 3.dp,
            shadowElevation = 3.dp,
            border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.22f))
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "Conversation Focus",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onSurface,
                            fontWeight = FontWeight.SemiBold
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        AnimatedContent(
                            targetState = focusLabel,
                            label = "focus_label"
                        ) { label ->
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    FilledTonalIconButton(
                        onClick = onOpenPicker
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Choose pets"
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                QuickScopeRow(
                    selectedScope = quickScope,
                    isGeneralSelected = selectedPetIds.isEmpty(),
                    onScopeSelected = onScopeSelected,
                    onGeneralSelected = onClear
                )

                Spacer(modifier = Modifier.height(12.dp))

                CompactSafetyNotice()
            }
        }
    }
}
