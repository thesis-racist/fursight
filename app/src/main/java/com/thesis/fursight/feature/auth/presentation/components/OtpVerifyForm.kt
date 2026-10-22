package com.thesis.fursight.feature.auth.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalLayoutApi::class)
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
    // Plain `remember`, never `rememberSaveable`: the code is an authentication
    // secret and must not reach the saved-instance-state bundle.
    var otp by remember { mutableStateOf("") }

    val requiredLength = if (isSixDigit) 6 else 4
    val canVerify = otp.length == requiredLength && otp.all { it.isDigit() }

    LaunchedEffect(otp) {
        if (canVerify) {
            onVerify(otp)
        }
    }

    val displayTitle = title.takeIf { it.isNotBlank() } ?: "Code sent to"
    val displaySubtitle = subtitle.takeIf { it.isNotBlank() } ?: email

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            text = displayTitle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall
        )
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant
            )
        ) {
            Text(
                text = if (displaySubtitle.isBlank()) "—" else displaySubtitle,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        OtpCodeInput(
            value = otp,
            onValueChange = { otp = it },
            length = requiredLength,
            isError = authError != null
        )

        Button(
            onClick = { onVerify(otp) },
            modifier = Modifier.fillMaxWidth(),
            enabled = canVerify,
            colors = authButtonColors(),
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

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.Center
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
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    fontWeight = FontWeight.SemiBold
                )
            }
            TextButton(onClick = onChangeEmail) {
                Text(
                    "Change email",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Shown on every registration, including genuinely new signups, so the
        // wording cannot be used to infer whether an account already exists.
        if (showSignInHint) {
            Text(
                text = "Didn't get a code? Try logging in.",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
        }

        TextButton(
            onClick = onBackToLogin,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text(
                "Back to Login",
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
