package com.thesis.fursight.feature.dashboard.presentation.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.thesis.fursight.feature.dashboard.presentation.state.PetCareCardState
import com.thesis.fursight.feature.dashboard.presentation.state.PetMoodState
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
internal fun StackedPetCards(
    cards: List<PetCareCardState>,
    currentIndex: Int,
    onIndexChange: (Int) -> Unit,
    onPetSelected: (PetCareCardState) -> Unit,
    moodByPetId: Map<String, PetMoodState> = emptyMap(),
    extras: PetCardExtras = PetCardExtras()
) {
    val cardIds = cards.map { it.pet.id }
    val activeIndex = currentIndex.coerceIn(0, cards.lastIndex)
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    var dragOffset by remember { mutableFloatStateOf(0f) }
    var settleJob by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(cardIds) {
        settleJob?.cancel()
        dragOffset = 0f
    }

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val peek = 28.dp
        val cardWidth = maxWidth - if (cards.size > 1) peek else 0.dp
        val cardWidthPx = with(density) { cardWidth.toPx() }
        val peekPx = with(density) { peek.toPx() }
        val reveal = if (cardWidthPx > 0f) {
            (abs(dragOffset) / cardWidthPx).coerceIn(0f, 1f)
        } else {
            0f
        }
        val backIndex = when {
            cards.size < 2 -> null
            dragOffset > 0f && activeIndex > 0 -> activeIndex - 1
            activeIndex < cards.lastIndex -> activeIndex + 1
            activeIndex > 0 -> activeIndex - 1
            else -> null
        }

        if (backIndex != null) {
            val isNext = backIndex > activeIndex
            val side = if (isNext) 1f else -1f
            PetCareCard(
                card = cards[backIndex],
                mood = moodByPetId[cards[backIndex].pet.id],
                brief = extras.briefs[cards[backIndex].pet.id],
                checks = extras.checks[cards[backIndex].pet.id],
                onClick = {},
                enabled = false,
                modifier = Modifier
                    .width(cardWidth)
                    .offset {
                        IntOffset((side * peekPx * (1f - reveal)).roundToInt(), 0)
                    }
                    .graphicsLayer {
                        scaleX = 0.97f + 0.03f * reveal
                        scaleY = 0.97f + 0.03f * reveal
                        alpha = 0.68f + 0.32f * reveal
                    }
                    .blur((8f * (1f - reveal)).dp)
            )
        }

        val swipeModifier = if (cards.size > 1) {
            Modifier.pointerInput(cardIds, activeIndex, cardWidthPx) {
                var velocityTracker = VelocityTracker()
                detectHorizontalDragGestures(
                    onDragStart = {
                        settleJob?.cancel()
                        velocityTracker = VelocityTracker()
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        velocityTracker.addPosition(
                            change.previousUptimeMillis,
                            change.previousPosition
                        )
                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        val lowerBound = if (activeIndex < cards.lastIndex) -cardWidthPx else 0f
                        val upperBound = if (activeIndex > 0) cardWidthPx else 0f
                        dragOffset = (dragOffset + dragAmount).coerceIn(lowerBound, upperBound)
                    },
                    onDragEnd = {
                        val velocity = velocityTracker.calculateVelocity().x
                        val threshold = cardWidthPx * 0.2f
                        val direction = when {
                            activeIndex < cards.lastIndex &&
                                (dragOffset < -threshold || velocity < -900f) -> 1
                            activeIndex > 0 &&
                                (dragOffset > threshold || velocity > 900f) -> -1
                            else -> 0
                        }
                        val target = when (direction) {
                            1 -> -cardWidthPx
                            -1 -> cardWidthPx
                            else -> 0f
                        }
                        settleJob = scope.launch {
                            animate(
                                initialValue = dragOffset,
                                targetValue = target,
                                animationSpec = tween(220, easing = FastOutSlowInEasing)
                            ) { value, _ -> dragOffset = value }
                            if (direction != 0) onIndexChange(activeIndex + direction)
                            dragOffset = 0f
                        }
                    },
                    onDragCancel = {
                        settleJob = scope.launch {
                            animate(
                                initialValue = dragOffset,
                                targetValue = 0f,
                                animationSpec = tween(180)
                            ) { value, _ ->
                                dragOffset = value
                            }
                        }
                    }
                )
            }
        } else {
            Modifier
        }

        val activeCard = cards[activeIndex]
        val activeBrief = extras.briefs[activeCard.pet.id]
        PetCareCard(
            card = cards[activeIndex],
            mood = moodByPetId[cards[activeIndex].pet.id],
            onClick = { onPetSelected(cards[activeIndex]) },
            brief = activeBrief,
            checks = extras.checks[activeCard.pet.id],
            modifier = Modifier
                .width(cardWidth)
                .offset { IntOffset(dragOffset.roundToInt(), 0) }
                .then(swipeModifier)
        )
    }
}
