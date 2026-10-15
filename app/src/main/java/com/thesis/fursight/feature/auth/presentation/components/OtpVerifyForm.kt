package com.thesis.fursight.feature.auth.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun OtpVerifyForm(
    email: String,
    isSixDigit: Boolean = false,
    title: String = "",
    subtitle: String = "",
    onVerify: (otp: String) -> Unit,
    onResend: () -> Unit,
    onChangeEmail: () -> Unit,
    onBackToLogin: () -> Unit,
    showSignInHint: Boolean = false,
    authError: String? = null,
    authNotice: String? = null,
    resendSecondsRemaining: Int = 0
) {
    val focusManager = LocalFocusManager.current

    var d1 by remember { mutableStateOf("") }
    var d2 by remember { mutableStateOf("") }
    var d3 by remember { mutableStateOf("") }
    var d4 by remember { mutableStateOf("") }
    var d5 by remember { mutableStateOf("") }
    var d6 by remember { mutableStateOf("") }

    val otp = if (isSixDigit) {
        (d1 + d2 + d3 + d4 + d5 + d6).trim()
    } else {
        (d1 + d2 + d3 + d4).trim()
    }
    val requiredLength = if (isSixDigit) 6 else 4
    val canVerify = otp.length == requiredLength && otp.all { it.isDigit() }


    LaunchedEffect(otp) {
        if (canVerify) {
            onVerify(otp)
        }
    }


    val displayTitle = title.takeIf { it.isNotBlank() } ?: "Code sent to:"
    val displaySubtitle = subtitle.takeIf { it.isNotBlank() } ?: email

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = displayTitle,
            color = Color.White.copy(alpha = 0.75f),
            style = MaterialTheme.typography.bodySmall
        )
        Text(
            text = if (displaySubtitle.isBlank()) "—" else displaySubtitle,
            color = Color.White,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OtpBox(d1, onValue = { d1 = it; if (it.isNotEmpty()) focusManager.moveFocus(FocusDirection.Next) }, focusManager)
            OtpBox(d2, onValue = { d2 = it; if (it.isNotEmpty()) focusManager.moveFocus(FocusDirection.Next) }, focusManager)
            OtpBox(d3, onValue = { d3 = it; if (it.isNotEmpty()) focusManager.moveFocus(FocusDirection.Next) }, focusManager)
            OtpBox(d4, onValue = { d4 = it; if (it.isNotEmpty() && !isSixDigit) focusManager.clearFocus() else if (it.isNotEmpty()) focusManager.moveFocus(FocusDirection.Next) }, focusManager)
            if (isSixDigit) {
                OtpBox(d5, onValue = { d5 = it; if (it.isNotEmpty()) focusManager.moveFocus(FocusDirection.Next) }, focusManager)
                OtpBox(d6, onValue = { d6 = it; if (it.isNotEmpty()) focusManager.clearFocus() }, focusManager)
            }
        }

        Button(
            onClick = { onVerify(otp) },
            modifier = Modifier.fillMaxWidth(),
            enabled = canVerify,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF14B8A6),
                contentColor = Color.Black,
                disabledContainerColor = Color(0xFF14B8A6).copy(alpha = 0.22f),
                disabledContentColor = Color.White.copy(alpha = 0.70f)
            ),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Verify", fontWeight = FontWeight.ExtraBold)
        }

        if (authNotice != null) {
            AuthNoticeBanner(message = authNotice)
        }

        if (authError != null) {
            AuthErrorBanner(message = authError)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(
                onClick = onResend,
                enabled = resendSecondsRemaining == 0
            ) {
                Text(
                    text = if (resendSecondsRemaining > 0) {
                        "Resend in ${resendSecondsRemaining}s"
                    } else {
                        "Resend code"
                    },
                    color = if (resendSecondsRemaining > 0) {
                        Color.White.copy(alpha = 0.70f)
                    } else {
                        Color.White
                    }
                )
            }
            TextButton(onClick = onChangeEmail) { Text("Change email", color = Color.White) }
        }

        // Shown on every registration, including genuinely new signups, so the
        // wording cannot be used to infer whether an account already exists.
        if (showSignInHint) {
            Text(
                text = "Didn't get a code? Try logging in.",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                color = Color.White.copy(alpha = 0.85f),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
        }

        TextButton(
            onClick = onBackToLogin,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text("Back to Login", color = Color.White.copy(alpha = 0.9f))
        }
    }
}