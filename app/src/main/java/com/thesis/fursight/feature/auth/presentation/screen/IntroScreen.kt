package com.thesis.fursight.feature.auth.presentation.screen

import androidx.annotation.DrawableRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.thesis.fursight.R
import com.thesis.fursight.core.ui.theme.rememberAmbientMotionEnabled
import com.thesis.fursight.feature.auth.presentation.components.AuthBrand
import kotlinx.coroutines.launch

private data class IntroSlide(
    @DrawableRes val photo: Int,
    val headline: String,
    val body: String
)

private val IntroSlides = listOf(
    IntroSlide(
        R.drawable.intro_photo_1,
        "Care that feels like home",
        "Keep every pet's health, routines and records in one calm place."
    ),
    IntroSlide(
        R.drawable.intro_photo_2,
        "Stay on top of their health",
        "Quick logs, vaccine reminders and AI guidance, made for dogs and cats."
    ),
    IntroSlide(
        R.drawable.intro_photo_3,
        "Find help close by",
        "Locate nearby vet clinics in seconds when it matters most."
    )
)

// The intro is always drawn over photography, so it uses fixed light-on-dark colours
// instead of the theme's scheme.
private val IntroAccent = Color(0xFF5FD3C1)
private val IntroOnAccent = Color(0xFF00342D)

/**
 * First-launch intro for new users: a full-bleed pet photo with a slow Ken-Burns
 * zoom and pan, the FurSight logo, and a short three-step pitch. The last slide
 * hands off to registration or sign-in.
 */
@Composable
fun IntroScreen(
    onCreateAccount: () -> Unit,
    onHaveAccount: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { IntroSlides.size })
    val scope = rememberCoroutineScope()
    val isLast = pagerState.currentPage == IntroSlides.lastIndex

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF04101A))) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            KenBurnsPhoto(IntroSlides[page].photo)
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color(0x9904101A),
                        0.30f to Color(0x0004101A),
                        0.46f to Color(0x0004101A),
                        1f to Color(0xEE04101A)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AuthBrand(logoSize = 84.dp, showWordmark = false)

            Box(modifier = Modifier.weight(1f))

            Column(
                modifier = Modifier.widthIn(max = 480.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Crossfade(
                    targetState = pagerState.currentPage,
                    animationSpec = tween(350),
                    label = "intro_text"
                ) { page ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = IntroSlides[page].headline,
                            color = Color.White,
                            style = androidx.compose.material3.MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = IntroSlides[page].body,
                            color = Color(0xFFDBE8E9),
                            style = androidx.compose.material3.MaterialTheme.typography.bodyLarge
                        )
                    }
                }

                Button(
                    onClick = {
                        if (isLast) {
                            onCreateAccount()
                        } else {
                            scope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .padding(top = 8.dp),
                    shape = RoundedCornerShape(15.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = IntroAccent,
                        contentColor = IntroOnAccent
                    )
                ) {
                    Text(
                        if (isLast) "Create account" else "Continue",
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                if (isLast) {
                    OutlinedButton(
                        onClick = onHaveAccount,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp),
                        shape = RoundedCornerShape(15.dp),
                        border = BorderStroke(1.dp, Color(0x66FFFFFF)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color(0x1AFFFFFF),
                            contentColor = Color.White
                        )
                    ) {
                        Text("I already have an account", fontWeight = FontWeight.Bold)
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    repeat(IntroSlides.size) { index ->
                        val selected = index == pagerState.currentPage
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .height(5.dp)
                                .widthIn(min = if (selected) 38.dp else 22.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(if (selected) IntroAccent else Color(0x66FFFFFF))
                        )
                    }
                }
            }
        }
    }
}

/** A photo that slowly zooms and drifts; stays still when ambient motion is off. */
@Composable
private fun KenBurnsPhoto(@DrawableRes photo: Int) {
    val motionEnabled = rememberAmbientMotionEnabled()
    val transition = rememberInfiniteTransition(label = "Ken Burns")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "Ken Burns progress"
    )
    val t = if (motionEnabled) progress else 0f

    Image(
        painter = painterResource(photo),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val zoom = 1.06f + 0.12f * t
                scaleX = zoom
                scaleY = zoom
                translationX = (t - 0.5f) * size.width * 0.04f
                translationY = (0.5f - t) * size.height * 0.02f
            }
    )
}
