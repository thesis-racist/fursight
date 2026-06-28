package com.learning.multipet.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.learning.multipet.viewmodel.SessionViewModel

private enum class AuthMode {
    Login,
    Register,
    OtpVerify,
    ForgotPasswordEmail,   // Enter email for password reset
    ForgotPasswordOtp,     // Enter 6-digit OTP
    ForgotPasswordReset    // Enter new password
}

@Composable
fun LoginScreen(
    onLogin: (email: String, password: String, rememberMe: Boolean) -> Unit = { _, _, _ -> },
    onRegister: (email: String, password: String) -> Unit = { _, _ -> },
    onVerifyOtp: (email: String, otp: String) -> Unit = { _, _ -> },
    onResendOtp: (email: String) -> Unit = { _ -> },
    onGoogleSignIn: (rememberMe: Boolean) -> Unit = {},
    // Password reset callbacks
    onForgotPassword: (email: String, onSuccess: () -> Unit) -> Unit = { _, _ -> },
    onVerifyResetOtp: (otp: String, onSuccess: () -> Unit) -> Unit = { _, _ -> },
    onResetPassword: (newPassword: String, onSuccess: () -> Unit) -> Unit = { _, _ -> },
    onCancelPasswordReset: () -> Unit = { },
    emailAuthStep: SessionViewModel.EmailAuthStep = SessionViewModel.EmailAuthStep.None,
    pendingRegistrationEmail: String = "",
    isVerificationFromLogin: Boolean = false,
    showResendOtpButton: Boolean = false,
    onVerifyPasswordAndLink: ((email: String, password: String) -> Unit)? = null,
    pendingLinkingEmail: String? = null,
    onCancelLinking: () -> Unit = {},
    onBackToLoginFromOtp: () -> Unit = {},
    onAuthSuccess: () -> Unit,
    pendingPasswordResetEmail: String = ""
) {
    var mode by remember { mutableStateOf(AuthMode.Login) }
    var sharedEmail by remember { mutableStateOf("") }
    var isLoginVerification by remember { mutableStateOf(false) }

    // Watch for emailAuthStep changes to automatically switch to OTP verify mode
    LaunchedEffect(emailAuthStep) {
        when (emailAuthStep) {
            SessionViewModel.EmailAuthStep.RegistrationOtp -> {
                if (pendingRegistrationEmail.isNotBlank()) {
                    sharedEmail = pendingRegistrationEmail
                    isLoginVerification = false
                    mode = AuthMode.OtpVerify
                }
            }
            SessionViewModel.EmailAuthStep.LoginNeedsVerification -> {
                if (pendingRegistrationEmail.isNotBlank()) {
                    sharedEmail = pendingRegistrationEmail
                    isLoginVerification = true
                    mode = AuthMode.OtpVerify
                }
            }
            else -> { /* No action needed for other states */ }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedLoginBackground()
        FloatingOrbs()

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF08111F).copy(alpha = 0.52f),
                            Color(0xFF08111F).copy(alpha = 0.28f),
                            Color(0xFF08111F).copy(alpha = 0.58f)
                        )
                    )
                )
        )

        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color.White.copy(alpha = 0.10f),
            tonalElevation = 0.dp,
            shadowElevation = 10.dp,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(20.dp)
                .fillMaxWidth()
                .border(
                    width = 1.dp,
                    color = Color.White.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(28.dp)
                )
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = when (mode) {
                        AuthMode.Login -> "Welcome back"
                        AuthMode.Register -> "Create your account"
                        AuthMode.OtpVerify -> if (isLoginVerification) "Verify to continue" else "Verify your email"
                        AuthMode.ForgotPasswordEmail -> "Reset your password"
                        AuthMode.ForgotPasswordOtp -> "Verify reset code"
                        AuthMode.ForgotPasswordReset -> "Create new password"
                    },
                    color = Color.White.copy(alpha = 0.96f),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold
                )

                Text(
                    text = when (mode) {
                        AuthMode.Login -> "Login to continue to FurSight Dashboard"
                        AuthMode.Register -> "Register with your email to get started"
                        AuthMode.OtpVerify -> if (isLoginVerification) {
                            "Please verify your email before logging in. Enter the 6-digit code sent to your email."
                        } else {
                            "Enter the 6-digit code sent to your email"
                        }
                        AuthMode.ForgotPasswordEmail -> "Enter your email to receive a password reset code"
                        AuthMode.ForgotPasswordOtp -> "Enter the 6-digit code we sent to your email"
                        AuthMode.ForgotPasswordReset -> "Enter and confirm your new password"
                    },
                    color = Color.White.copy(alpha = 0.74f),
                    style = MaterialTheme.typography.bodyMedium
                )

                AnimatedContent(
                    targetState = mode,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "auth_mode"
                ) { m ->
                    when (m) {
                        AuthMode.Login -> LoginForm(
                            onLogin = { email, pass, rememberMe ->
                                onLogin(email, pass, rememberMe)
                            },
                            onGoogleSignIn = onGoogleSignIn,
                            onGoRegister = { mode = AuthMode.Register },
                            onForgotPassword = { mode = AuthMode.ForgotPasswordEmail }
                        )

                        AuthMode.Register -> RegisterForm(
                            onCreateAccount = { email, pass ->
                                sharedEmail = email
                                onRegister(email, pass)
                                // Note: Navigation to OTP screen is handled by emailAuthStep LaunchedEffect
                            },
                            onGoogleSignIn = onGoogleSignIn,
                            onBackToLogin = { mode = AuthMode.Login }
                        )

                        AuthMode.OtpVerify -> OtpVerifyForm(
                            email = sharedEmail,
                            isSixDigit = true,
                            title = "",
                            subtitle = "",
                            onVerify = { otp ->
                                onVerifyOtp(sharedEmail, otp)
                            },
                            onResend = { onResendOtp(sharedEmail) },
                            onChangeEmail = {
                                sharedEmail = ""
                                mode = AuthMode.Register
                            },
                            onBackToLogin = {
                                mode = AuthMode.Login
                                onBackToLoginFromOtp()
                            }
                        )

                        AuthMode.ForgotPasswordEmail -> ForgotPasswordEmailForm(
                            onSubmit = { email ->
                                sharedEmail = email
                                onForgotPassword(email, { mode = AuthMode.ForgotPasswordOtp })
                            },
                            onBackToLogin = {
                                mode = AuthMode.Login
                                onCancelPasswordReset()
                            }
                        )

                        AuthMode.ForgotPasswordOtp -> OtpVerifyForm(
                            email = sharedEmail,
                            isSixDigit = true,
                            title = "Verify Reset Code",
                            subtitle = "Enter the 6-digit code sent to your email",
                            onVerify = { otp ->
                                onVerifyResetOtp(otp, { mode = AuthMode.ForgotPasswordReset })
                            },
                            onResend = {
                                onForgotPassword(sharedEmail, {})
                            },
                            onChangeEmail = {
                                mode = AuthMode.ForgotPasswordEmail
                            },
                            onBackToLogin = {
                                mode = AuthMode.Login
                                onCancelPasswordReset()
                            }
                        )

                        AuthMode.ForgotPasswordReset -> ForgotPasswordResetForm(
                            onSubmit = { newPassword ->
                                onResetPassword(newPassword) {
                                    mode = AuthMode.Login
                                }
                            },
                            onBackToLogin = {
                                mode = AuthMode.Login
                                onCancelPasswordReset()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimatedLoginBackground() {
    val transition = rememberInfiniteTransition(label = "login_bg")

    val shift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1400f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "gradient_shift"
    )

    val colors = listOf(
        Color(0xFF07111F),
        Color(0xFF10233B),
        Color(0xFF173C5A),
        Color(0xFF2A6C7E),
        Color(0xFF07111F)
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = colors,
                    start = Offset(shift, 0f),
                    end = Offset(shift + 1200f, 1800f)
                )
            )
    )
}

@Composable
private fun FloatingOrbs() {
    val transition = rememberInfiniteTransition(label = "orbs")

    val x1 by transition.animateFloat(
        initialValue = -40f,
        targetValue = 60f,
        animationSpec = infiniteRepeatable(
            animation = tween(8000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb1x"
    )

    val y1 by transition.animateFloat(
        initialValue = 0f,
        targetValue = 90f,
        animationSpec = infiniteRepeatable(
            animation = tween(10000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb1y"
    )

    val x2 by transition.animateFloat(
        initialValue = 30f,
        targetValue = -80f,
        animationSpec = infiniteRepeatable(
            animation = tween(11000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb2x"
    )

    val y2 by transition.animateFloat(
        initialValue = 20f,
        targetValue = -60f,
        animationSpec = infiniteRepeatable(
            animation = tween(9000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb2y"
    )

    val x3 by transition.animateFloat(
        initialValue = -20f,
        targetValue = 70f,
        animationSpec = infiniteRepeatable(
            animation = tween(13000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb3x"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .offset(x = x1.dp, y = y1.dp)
                .size(220.dp)
                .blur(48.dp)
                .background(
                    color = Color(0xFF18B6A4).copy(alpha = 0.22f),
                    shape = CircleShape
                )
        )

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = x2.dp, y = y2.dp)
                .size(260.dp)
                .blur(56.dp)
                .background(
                    color = Color(0xFF4B7BFF).copy(alpha = 0.18f),
                    shape = CircleShape
                )
        )

        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = x3.dp, y = (-24).dp)
                .size(240.dp)
                .blur(54.dp)
                .background(
                    color = Color(0xFF9B5CFF).copy(alpha = 0.16f),
                    shape = CircleShape
                )
        )
    }
}

@Composable
private fun LoginForm(
    onLogin: (String, String, Boolean) -> Unit,
    onGoogleSignIn: (Boolean) -> Unit,
    onGoRegister: () -> Unit,
    onForgotPassword: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var rememberMe by remember { mutableStateOf(true) }
    var showPassword by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AuthTextField(
            value = email,
            onValueChange = { email = it },
            label = "Email",
            keyboardType = KeyboardType.Email
        )

        AuthTextField(
            value = password,
            onValueChange = { password = it },
            label = "Password",
            keyboardType = KeyboardType.Password,
            isPassword = true,
            showPassword = showPassword,
            onTogglePassword = { showPassword = !showPassword }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = rememberMe,
                onCheckedChange = { rememberMe = it },
                colors = CheckboxDefaults.colors(
                    checkedColor = Color(0xFF14B8A6),
                    uncheckedColor = Color.White.copy(alpha = 0.70f),
                    checkmarkColor = Color.Black
                )
            )
            Text("Remember me", color = Color.White.copy(alpha = 0.90f))
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onForgotPassword) {
                Text("Forgot Password?", color = Color.White)
            }
        }

        Button(
            onClick = { onLogin(email.trim(), password, rememberMe) },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF14B8A6),
                contentColor = Color.Black
            ),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Login", fontWeight = FontWeight.ExtraBold)
        }

        GoogleButton(onClick = { onGoogleSignIn(rememberMe) })

        TextButton(
            onClick = onGoRegister,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text("No account? Register", color = Color.White)
        }
    }
}

@Composable
private fun RegisterForm(
    onCreateAccount: (String, String) -> Unit,
    onGoogleSignIn: (Boolean) -> Unit,
    onBackToLogin: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var showConfirm by remember { mutableStateOf(false) }

    val canRegister = email.isNotBlank() && password.isNotBlank() && password == confirm

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AuthTextField(
            value = email,
            onValueChange = { email = it },
            label = "Email",
            keyboardType = KeyboardType.Email
        )

        AuthTextField(
            value = password,
            onValueChange = { password = it },
            label = "Password",
            keyboardType = KeyboardType.Password,
            isPassword = true,
            showPassword = showPassword,
            onTogglePassword = { showPassword = !showPassword }
        )

        AuthTextField(
            value = confirm,
            onValueChange = { confirm = it },
            label = "Confirm password",
            keyboardType = KeyboardType.Password,
            isPassword = true,
            showPassword = showConfirm,
            onTogglePassword = { showConfirm = !showConfirm }
        )

        Button(
            onClick = { onCreateAccount(email.trim(), password) },
            modifier = Modifier.fillMaxWidth(),
            enabled = canRegister,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF14B8A6),
                contentColor = Color.Black
            ),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Create account", fontWeight = FontWeight.ExtraBold)
        }

        GoogleButton(onClick = { onGoogleSignIn(true) })

        TextButton(
            onClick = onBackToLogin,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text("Back to Login", color = Color.White)
        }
    }
}

@Composable
private fun OtpVerifyForm(
    email: String,
    isSixDigit: Boolean = false,
    title: String = "",
    subtitle: String = "",
    onVerify: (otp: String) -> Unit,
    onResend: () -> Unit,
    onChangeEmail: () -> Unit,
    onBackToLogin: () -> Unit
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

    // Auto-submit when all digits are entered
    LaunchedEffect(otp) {
        if (canVerify) {
            onVerify(otp)
        }
    }

    // Use provided title/subtitle or defaults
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
                contentColor = Color.Black
            ),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Verify", fontWeight = FontWeight.ExtraBold)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(onClick = onResend) { Text("Resend code", color = Color.White) }
            TextButton(onClick = onChangeEmail) { Text("Change email", color = Color.White) }
        }

        TextButton(
            onClick = onBackToLogin,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text("Back to Login", color = Color.White.copy(alpha = 0.9f))
        }
    }
}

@Composable
private fun OtpBox(
    value: String,
    onValue: (String) -> Unit,
    focusManager: FocusManager
) {
    OutlinedTextField(
        value = value,
        onValueChange = { raw ->
            val v = raw.takeLast(1).filter { it.isDigit() }
            onValue(v)
        },
        singleLine = true,
        textStyle = LocalTextStyle.current.copy(
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.ExtraBold
        ),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.NumberPassword,
            imeAction = ImeAction.Next
        ),
        keyboardActions = KeyboardActions(
            onNext = { focusManager.moveFocus(FocusDirection.Next) }
        ),
        modifier = Modifier
            .width(48.dp)
            .height(52.dp),
        shape = RoundedCornerShape(14.dp),
        colors = authFieldColors()
    )
}

@Composable
private fun AuthTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    keyboardType: KeyboardType,
    isPassword: Boolean = false,
    showPassword: Boolean = false,
    onTogglePassword: (() -> Unit)? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        visualTransformation = if (isPassword && !showPassword) PasswordVisualTransformation() else VisualTransformation.None,
        trailingIcon = {
            if (isPassword && onTogglePassword != null) {
                IconButton(onClick = onTogglePassword) {
                    Icon(
                        imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = "Toggle password",
                        tint = Color.White.copy(alpha = 0.85f)
                    )
                }
            }
        },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = authFieldColors()
    )
}

@Composable
private fun GoogleButton(onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        border = ButtonDefaults.outlinedButtonBorder.copy(
            brush = Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.24f),
                    Color.White.copy(alpha = 0.12f)
                )
            )
        ),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
    ) {
        Text("Continue with Google", fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun authFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Color(0xFF14B8A6),
    unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
    focusedLabelColor = Color.White,
    unfocusedLabelColor = Color.White.copy(alpha = 0.75f),
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    cursorColor = Color(0xFF14B8A6),
    focusedContainerColor = Color.White.copy(alpha = 0.08f),
    unfocusedContainerColor = Color.White.copy(alpha = 0.06f)
)

/**
 * Dialog for entering password to link Google account with existing email/password account.
 *
 * @param email The email address of the existing account
 * @param onConfirm Callback when user confirms with password
 * @param onDismiss Callback when user cancels the dialog
 */
@Composable
fun LinkAccountPasswordDialog(
    email: String,
    onConfirm: (password: String) -> Unit,
    onDismiss: () -> Unit
) {
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "Connect Your Accounts",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "We found another account with this email ($email). To connect them, please enter your password."
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password") },
                    singleLine = true,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = "Toggle password"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(password) },
                enabled = password.isNotBlank()
            ) {
                Text("Connect")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

/**
 * Form for entering email address to request password reset.
 */
@Composable
private fun ForgotPasswordEmailForm(
    onSubmit: (String) -> Unit,
    onBackToLogin: () -> Unit
) {
    var email by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AuthTextField(
            value = email,
            onValueChange = { email = it },
            label = "Email",
            keyboardType = KeyboardType.Email
        )

        Button(
            onClick = { onSubmit(email.trim()) },
            modifier = Modifier.fillMaxWidth(),
            enabled = email.isNotBlank(),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF14B8A6),
                contentColor = Color.Black
            ),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Send Reset Code", fontWeight = FontWeight.ExtraBold)
        }

        TextButton(
            onClick = onBackToLogin,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text("Back to Login", color = Color.White)
        }
    }
}

/**
 * Form for entering and confirming new password after OTP verification.
 */
@Composable
private fun ForgotPasswordResetForm(
    onSubmit: (String) -> Unit,
    onBackToLogin: () -> Unit
) {
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var showConfirm by remember { mutableStateOf(false) }

    val canSubmit = password.isNotBlank() &&
                    password.length >= 6 &&
                    password == confirmPassword

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AuthTextField(
            value = password,
            onValueChange = { password = it },
            label = "New password",
            keyboardType = KeyboardType.Password,
            isPassword = true,
            showPassword = showPassword,
            onTogglePassword = { showPassword = !showPassword }
        )

        AuthTextField(
            value = confirmPassword,
            onValueChange = { confirmPassword = it },
            label = "Confirm password",
            keyboardType = KeyboardType.Password,
            isPassword = true,
            showPassword = showConfirm,
            onTogglePassword = { showConfirm = !showConfirm }
        )

        // Validation hint
        if (password.isNotBlank() && password.length < 6) {
            Text(
                text = "Password must be at least 6 characters",
                color = Color(0xFFFF6B6B),
                style = MaterialTheme.typography.bodySmall
            )
        } else if (confirmPassword.isNotBlank() && password != confirmPassword) {
            Text(
                text = "Passwords do not match",
                color = Color(0xFFFF6B6B),
                style = MaterialTheme.typography.bodySmall
            )
        }

        Button(
            onClick = { onSubmit(password) },
            modifier = Modifier.fillMaxWidth(),
            enabled = canSubmit,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF14B8A6),
                contentColor = Color.Black
            ),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Reset Password", fontWeight = FontWeight.ExtraBold)
        }

        TextButton(
            onClick = onBackToLogin,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text("Back to Login", color = Color.White)
        }
    }
}