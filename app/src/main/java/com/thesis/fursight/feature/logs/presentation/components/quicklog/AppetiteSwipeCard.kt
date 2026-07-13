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
import com.thesis.fursight.feature.dashboard.presentation.screen.AppetiteLevel
import com.thesis.fursight.feature.dashboard.presentation.screen.appetiteUiModel

@Composable
internal fun AppetiteSwipeCard(
    level: AppetiteLevel,
    selected: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val model = appetiteUiModel(level)
    val accent = when (level) {
        AppetiteLevel.VERY_POOR -> Color(0xFFE57373)
        AppetiteLevel.LOW -> Color(0xFFFFB74D)
        AppetiteLevel.NORMAL -> Color(0xFFFFD54F)
        AppetiteLevel.GOOD -> Color(0xFF81C784)
        AppetiteLevel.VERY_GOOD -> Color(0xFF4DB6AC)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = accent.copy(alpha = if (selected) 0.13f else 0.09f),
        border = BorderStroke(
            width = if (selected) 1.4.dp else 1.dp,
            color = accent.copy(alpha = if (selected) 0.48f else 0.28f)
        ),
        tonalElevation = if (selected) 4.dp else 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.surface.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.30f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = model.iconRes),
                        contentDescription = model.title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            SmallInfoBadge(text = "Appetite level")

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = model.title,
                style = MaterialTheme.typography.headlineSmall,
                color = colors.onSurface,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = model.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))

            Surface(
                shape = RoundedCornerShape(100.dp),
                color = accent.copy(alpha = 0.12f)
            ) {
                Text(
                    text = "${level.score}/5",
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = accent.copy(alpha = 0.95f),
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}