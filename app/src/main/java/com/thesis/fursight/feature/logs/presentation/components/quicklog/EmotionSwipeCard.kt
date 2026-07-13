package com.thesis.fursight.feature.logs.presentation.components.quicklog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.thesis.fursight.core.ui.components.SmallInfoBadge
import com.thesis.fursight.feature.dashboard.presentation.screen.PetEmotion
import com.thesis.fursight.feature.dashboard.presentation.screen.emotionImageRes
import com.thesis.fursight.feature.dashboard.presentation.screen.emotionUiModel
import com.thesis.fursight.feature.pets.domain.model.Pet
import com.thesis.fursight.feature.pets.domain.model.Species

@Composable
internal fun EmotionSwipeCard(
    pet: Pet,
    emotion: PetEmotion,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val model = emotionUiModel(emotion)
    val speciesLabel = if (pet.species == Species.CAT) "Cat" else "Dog"
    val imageRes = emotionImageRes(pet, emotion)

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = model.accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, model.accent.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.White.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, model.accent.copy(alpha = 0.35f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = imageRes),
                        contentDescription = "${emotion.label} $speciesLabel emotion",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            SmallInfoBadge(text = "$speciesLabel emotion")

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = model.title,
                style = MaterialTheme.typography.headlineSmall,
                color = colors.onSurface,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = model.description,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )
        }
    }
}