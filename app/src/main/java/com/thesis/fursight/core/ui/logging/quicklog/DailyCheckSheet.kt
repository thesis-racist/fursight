package com.thesis.fursight.core.ui.logging.quicklog

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.thesis.fursight.core.model.Pet

/** The three daily checks, in the order the Daily check sheet asks them. */
internal enum class DailyCheckStep(val title: String) {
    APPETITE("Appetite"),
    STOOL("Stool"),
    ENERGY("Energy & mood")
}

/** What the owner picked in one Daily check; a step that was already logged today is null. */
internal data class DailyCheckResult(
    val appetite: AppetiteLevel?,
    val stool: StoolLevel?,
    val emotion: PetEmotion?
)

/**
 * Appetite, stool and energy in one sheet instead of three trips. It asks only the checks
 * still missing today, and every step needs an explicit pick before moving on.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DailyCheckSheet(
    pet: Pet,
    steps: List<DailyCheckStep>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (DailyCheckResult) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var index by remember { mutableIntStateOf(0) }
    var appetite by remember { mutableStateOf(AppetiteLevel.NORMAL) }
    var stool by remember { mutableStateOf(StoolLevel.NORMAL) }
    var emotion by remember { mutableStateOf(PetEmotion.JOY) }
    var picked by remember { mutableStateOf(emptySet<DailyCheckStep>()) }
    val step = steps.getOrNull(index) ?: return
    val isLast = index == steps.lastIndex
    val stepPicked = step in picked

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        dragHandle = null
    ) {
        Column(modifier = Modifier.fillMaxWidth().fillMaxHeight(0.9f)) {
            Box(
                modifier = Modifier.padding(top = 10.dp).size(width = 38.dp, height = 5.dp)
                    .align(Alignment.CenterHorizontally)
                    .background(colors.outlineVariant, CircleShape)
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 18.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Daily check", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("For ${pet.name} · Today · ${index + 1} of ${steps.size}",
                        style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close daily check")
                }
            }
            StepDots(steps, index, picked, Modifier.padding(horizontal = 20.dp, vertical = 12.dp))
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                AnimatedContent(targetState = step, label = "Daily check step") { current ->
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(
                            when (current) {
                                DailyCheckStep.APPETITE -> "How was ${pet.name}'s appetite?"
                                DailyCheckStep.STOOL -> "How was ${pet.name}'s stool?"
                                DailyCheckStep.ENERGY -> "How is ${pet.name} feeling today?"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        when (current) {
                            DailyCheckStep.APPETITE -> AppetiteSwipeSelector(
                                selected = appetite, onSelected = { appetite = it },
                                onPick = { picked = picked + current }
                            )
                            DailyCheckStep.STOOL -> StoolSwipeSelector(
                                selected = stool, onSelected = { stool = it },
                                onPick = { picked = picked + current }
                            )
                            DailyCheckStep.ENERGY -> EmotionSwipeSelector(
                                pet = pet, selectedEmotion = emotion, onSelectedEmotion = { emotion = it },
                                onPick = { picked = picked + current }
                            )
                        }
                    }
                }
            }
            Surface(color = colors.surface, shadowElevation = 6.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (index > 0) {
                        OutlinedButton(onClick = { index-- }, enabled = !isSaving,
                            shape = RoundedCornerShape(17.dp)) { Text("Back") }
                    }
                    Button(
                        onClick = {
                            if (isLast) {
                                onSave(
                                    DailyCheckResult(
                                        appetite = appetite.takeIf { DailyCheckStep.APPETITE in steps },
                                        stool = stool.takeIf { DailyCheckStep.STOOL in steps },
                                        emotion = emotion.takeIf { DailyCheckStep.ENERGY in steps }
                                    )
                                )
                            } else {
                                index++
                            }
                        },
                        enabled = stepPicked && !isSaving,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(17.dp)
                    ) {
                        Text(
                            when {
                                !stepPicked -> "Swipe or tap to choose"
                                isSaving -> "Saving…"
                                isLast -> "Save ${steps.size} check${if (steps.size == 1) "" else "s"}"
                                else -> "Next · ${steps[index + 1].title}"
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StepDots(
    steps: List<DailyCheckStep>,
    current: Int,
    picked: Set<DailyCheckStep>,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = modifier.fillMaxWidth().semantics {
            contentDescription = "Step ${current + 1} of ${steps.size}"
        },
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        steps.forEachIndexed { i, step ->
            Box(
                Modifier.weight(1f).height(5.dp).background(
                    when {
                        i == current -> colors.primary
                        step in picked -> colors.primary.copy(alpha = 0.45f)
                        else -> colors.surfaceContainerHigh
                    },
                    RoundedCornerShape(50)
                )
            )
        }
    }
}
