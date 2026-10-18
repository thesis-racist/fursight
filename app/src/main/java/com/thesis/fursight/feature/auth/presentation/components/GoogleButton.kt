package com.thesis.fursight.feature.auth.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.thesis.fursight.R

// Google's sign-in button guidelines: neutral light/dark surfaces, the unmodified
// multicolour "G" on the left, and a 1dp neutral outline.
private val GoogleLightSurface = Color(0xFFFFFFFF)
private val GoogleLightText = Color(0xFF1F1F1F)
private val GoogleLightStroke = Color(0xFF747775)
private val GoogleDarkSurface = Color(0xFF131314)
private val GoogleDarkText = Color(0xFFE3E3E3)
private val GoogleDarkStroke = Color(0xFF8E918F)

@Composable
fun GoogleButton(
    onClick: () -> Unit,
    label: String = "Continue with Google"
) {
    val dark = authIsDark()
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, if (dark) GoogleDarkStroke else GoogleLightStroke),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (dark) GoogleDarkSurface else GoogleLightSurface,
            contentColor = if (dark) GoogleDarkText else GoogleLightText
        )
    ) {
        Image(
            painter = painterResource(R.drawable.ic_google_g),
            contentDescription = null,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.size(12.dp))
        Text(label, fontWeight = FontWeight.Medium)
    }
}
