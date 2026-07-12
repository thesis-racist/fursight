package com.thesis.fursight.feature.vets.presentation.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.thesis.fursight.feature.vets.domain.model.VetClinicUi

@Composable
fun VetClinicDetailSheet(
    clinic: VetClinicUi,
    onClose: () -> Unit
) {
    val colors = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .navigationBarsPadding()
    ) {
        Text(
            text = clinic.name,
            style = MaterialTheme.typography.titleLarge,
            color = colors.onSurface,
            fontWeight = FontWeight.SemiBold
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = clinic.address,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(10.dp))

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = colors.primary.copy(alpha = 0.12f)
        ) {
            Text(
                text = clinic.distanceLabel,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                color = colors.primary,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        HorizontalDivider(color = colors.outline)

        Spacer(modifier = Modifier.height(18.dp))

        Button(
            onClick = onClose,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.primary,
                contentColor = colors.onPrimary
            ),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Close")
        }

        Spacer(modifier = Modifier.height(14.dp))
    }
}