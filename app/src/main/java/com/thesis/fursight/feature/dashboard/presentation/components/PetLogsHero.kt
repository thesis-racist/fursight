package com.thesis.fursight.feature.dashboard.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.thesis.fursight.core.model.Pet
import com.thesis.fursight.core.model.Species
import com.thesis.fursight.core.ui.components.icon
import com.thesis.fursight.core.ui.theme.FursightTheme
import com.thesis.fursight.core.util.formatPetAge
import java.util.Locale

@Composable
internal fun PetLogsHero(pet: Pet) {
    val colors = MaterialTheme.colorScheme
    Box(modifier = Modifier.fillMaxWidth().height(310.dp)) {
        if (pet.imageUri.isNullOrBlank()) {
            Box(
                modifier = Modifier.fillMaxSize().background(
                    Brush.linearGradient(
                        listOf(colors.primary.copy(alpha = 0.82f), FursightTheme.colors.imageScrim)
                    )
                ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.Pets,
                    contentDescription = null,
                    tint = FursightTheme.colors.onImage.copy(alpha = 0.18f),
                    modifier = Modifier.size(145.dp)
                )
            }
        } else {
            AsyncImage(
                model = pet.imageUri,
                contentDescription = "Photo of ${pet.name}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Box(
            modifier = Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.28f),
                    0.48f to Color.Transparent,
                    1f to FursightTheme.colors.imageScrim.copy(alpha = 0.92f)
                )
            )
        )
        Column(
            modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, bottom = 34.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                pet.name,
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = FursightTheme.colors.onImage,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                pet.breed.ifBlank { if (pet.species == Species.DOG) "Dog" else "Cat" },
                style = MaterialTheme.typography.titleMedium,
                color = FursightTheme.colors.onImage.copy(alpha = 0.91f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HeroFact(Icons.Rounded.Cake, formatPetAge(pet.birthDateMillis))
                HeroFact(Icons.Rounded.Pets, pet.sex.ifBlank { "Sex unknown" })
                pet.reproductiveStatus?.let { HeroFact(it.icon, it.label) }
                pet.weightKg?.let { weight ->
                    HeroFact(Icons.Rounded.MonitorWeight, String.format(Locale.US, "%.1f kg", weight))
                }
            }
        }
    }
}

@Composable
private fun HeroFact(icon: ImageVector, text: String) {
    val onImage = FursightTheme.colors.onImage
    Surface(
        shape = RoundedCornerShape(50),
        color = FursightTheme.colors.imageScrim.copy(alpha = 0.56f),
        border = BorderStroke(1.dp, onImage.copy(alpha = 0.32f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = onImage, modifier = Modifier.size(15.dp))
            Text(text, style = MaterialTheme.typography.labelMedium, color = onImage)
        }
    }
}
