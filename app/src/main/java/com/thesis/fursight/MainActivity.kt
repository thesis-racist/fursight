package com.thesis.fursight

import android.os.Bundle
import android.content.Intent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Pets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.thesis.fursight.core.ui.theme.AppTheme
import com.thesis.fursight.core.ui.theme.ThemeViewModel
import com.thesis.fursight.feature.auth.presentation.screen.LoginScreen
import com.thesis.fursight.feature.auth.presentation.state.EmailAuthStep
import com.thesis.fursight.feature.auth.presentation.viewmodel.AuthViewModel
import com.thesis.fursight.feature.chatbot.presentation.viewmodel.ChatbotViewModel
import com.thesis.fursight.feature.dashboard.presentation.screen.DashboardLoadingScreen
import com.thesis.fursight.feature.logs.presentation.viewmodel.LogsViewModel
import com.thesis.fursight.feature.pets.presentation.viewmodel.PetsViewModel
import com.thesis.fursight.feature.users.presentation.viewmodel.ProfileViewModel
import kotlinx.coroutines.delay
import org.koin.androidx.compose.koinViewModel

enum class BottomTab(
    val label: String,
    val icon: ImageVector,
    val title: String,
    val subtitle: String
) {
    Home(
        label = "Home",
        icon = Icons.Filled.Home,
        title = "Home",
        subtitle = "Pet care at a glance"
    ),
    Calendar(
        label = "Calendar",
        icon = Icons.Filled.DateRange,
        title = "Calendar",
        subtitle = "Logs and care history"
    ),
    Pets(
        label = "Pets",
        icon = Icons.Filled.Pets,
        title = "Pets",
        subtitle = "Manage pet profiles"
    ),
    Vets(
        label = "Vets",
        icon = Icons.Filled.LocationOn,
        title = "Vets",
        subtitle = "Nearby clinics"
    );
}

private enum class LaunchState {
    SPLASH,
    LOGIN,
    LOADING,
    DASHBOARD
}

class MainActivity : ComponentActivity() {
    private var openNotifications by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        openNotifications = intent?.getBooleanExtra("open_notifications", false) == true ||
            intent?.hasExtra("notificationId") == true
        setContent {
            AppRoot(
                openNotificationsOnLaunch = openNotifications,
                onNotificationsOpened = { openNotifications = false }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openNotifications = intent.getBooleanExtra("open_notifications", false) ||
            intent.hasExtra("notificationId")
    }
}

@Composable
fun AppRoot(
    openNotificationsOnLaunch: Boolean = false,
    onNotificationsOpened: () -> Unit = {},
    petsVm: PetsViewModel = koinViewModel(),
    logsVm: LogsViewModel = koinViewModel(),
    authVm: AuthViewModel = koinViewModel(),
    profileVm: ProfileViewModel = koinViewModel(),
    themeVm: ThemeViewModel = koinViewModel(),
    chatVm: ChatbotViewModel = koinViewModel()
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val googleSignInActivity = context as? android.app.Activity
    val isLoggedIn = authVm.isLoggedIn.collectAsState().value
    val isSessionChecked =
        authVm.isSessionChecked.collectAsState().value
    val themePreference =
        themeVm.themePreference.collectAsState().value
    val authError = authVm.authError.collectAsState().value
    val authNotice = authVm.authNotice.collectAsState().value
    val resendSecondsRemaining =
        authVm.resendSecondsRemaining.collectAsState().value
    val profileError =
        profileVm.state.collectAsState().value.errorMessage
    val isLoading = authVm.isLoading.collectAsState().value
    val emailAuthStep =
        authVm.emailAuthStep.collectAsState().value
    val pendingEmailForOtp =
        authVm.pendingEmailForOtp.collectAsState().value
    val pendingLinkingEmail =
        authVm.pendingLinkingEmail.collectAsState().value


    var launchState by remember { mutableStateOf(LaunchState.SPLASH) }
    val splashStartTime = remember { System.currentTimeMillis() }
    val minSplashDuration = 500L

    // Auth errors are rendered inline by the login screen so they stay visible
    // and are announced by TalkBack. Only surface them as a toast once the app
    // has moved past the login screen (for example the dashboard password
    // change, which has no inline form of its own).
    LaunchedEffect(authError) {
        authError?.let {
            if (launchState != LaunchState.LOGIN) {
                Toast.makeText(context, it, Toast.LENGTH_LONG).show()
                authVm.clearError()
            }
        }
    }

    LaunchedEffect(profileError) {
        profileError?.let { message ->
            Toast.makeText(
                context,
                message,
                Toast.LENGTH_LONG
            ).show()
            profileVm.clearError()
        }
    }


    LaunchedEffect(isSessionChecked, isLoggedIn) {
        if (launchState == LaunchState.SPLASH && isSessionChecked) {

            val elapsed = System.currentTimeMillis() - splashStartTime
            val remaining = (minSplashDuration - elapsed).coerceAtLeast(0)
            if (remaining > 0) {
                delay(remaining)
            }

            launchState = if (isLoggedIn) LaunchState.LOADING else LaunchState.LOGIN
        }
    }


    LaunchedEffect(emailAuthStep) {
        when (emailAuthStep) {
            EmailAuthStep.Complete -> {
                launchState = LaunchState.LOADING
            }
            EmailAuthStep.LoginNeedsVerification -> {

                Toast.makeText(
                    context,
                    "Please verify your email. A new code has been sent.",
                    Toast.LENGTH_LONG
                ).show()
            }
            else -> Unit
        }
    }

    AppTheme(themePreference = themePreference) {
        when (launchState) {
            LaunchState.SPLASH -> {

                Box(modifier = Modifier.fillMaxSize())
            }

            LaunchState.LOGIN -> {
                LoginScreen(
                    onLogin = { email, password, rememberMe ->
                        if (!isLoading) {
                            authVm.signIn(
                                email = email,
                                password = password,
                                rememberMe = rememberMe,
                                onSuccess = {
                                    profileVm.refreshUserProfile {
                                        launchState =
                                            LaunchState.LOADING
                                    }
                                },
                                onNeedsVerification = {}
                            )
                        }
                    },
                    onRegister = { email, password, rememberMe ->
                        if (!isLoading) {
                            authVm.signUp(
                                email = email,
                                password = password,
                                rememberMe = rememberMe
                            ) {}
                        }
                    },
                    onVerifyOtp = { _, otp ->
                        if (!isLoading) {
                            authVm.verifyRegistrationOtp(otp) {
                                profileVm.refreshUserProfile {
                                    launchState =
                                        LaunchState.LOADING
                                }
                            }
                        }
                    },
                    onResendOtp = { _ ->
                        authVm.resendRegistrationOtp()
                    },
                    onGoogleSignIn = { rememberMe ->
                        val activity = googleSignInActivity
                        if (!isLoading && activity != null) {
                            authVm.signInWithGoogle(
                                activity = activity,
                                rememberMe = rememberMe,
                                onSuccess = {
                                        displayName,
                                        avatarUrl ->
                                    profileVm.saveGoogleUserProfile(
                                        displayName = displayName,
                                        avatarUrl = avatarUrl
                                    ) {
                                        launchState = LaunchState.LOADING
                                    }
                                }
                            )
                        }
                    },
                    onForgotPassword = { email, onSuccess ->
                        if (!isLoading) {
                            authVm.sendPasswordResetEmail(email, onSuccess)
                        }
                    },
                    onVerifyResetOtp = { otp, onSuccess ->
                        if (!isLoading) {
                            authVm.verifyPasswordResetOtp(otp, onSuccess)
                        }
                    },
                    onResetPassword = { newPassword, onSuccess ->
                        if (!isLoading) {
                            authVm.updatePasswordAfterReset(newPassword) {
                                Toast.makeText(
                                    context,
                                    "Password updated. Please sign in with your new password.",
                                    Toast.LENGTH_LONG
                                ).show()
                                onSuccess()
                            }
                        }
                    },
                    onCancelPasswordReset = { authVm.cancelPasswordReset() },
                    emailAuthStep = emailAuthStep,
                    pendingRegistrationEmail = pendingEmailForOtp ?: "",
                    onVerifyPasswordAndLink = { email, password ->
                        authVm.verifyPasswordAndLinkGoogle(email, password) { success, _ ->
                            if (success) launchState = LaunchState.LOADING
                        }
                    },
                    pendingLinkingEmail = pendingLinkingEmail,
                    onCancelLinking = { authVm.cancelAccountLinking() },
                    onBackToLoginFromOtp = { authVm.resetEmailAuth() },
                    authError = authError,
                    authNotice = authNotice,
                    resendSecondsRemaining = resendSecondsRemaining,
                    isLoading = isLoading,
                    onClearAuthError = { authVm.clearError() }
                )
            }

            LaunchState.LOADING -> {

                DashboardLoadingScreen(
                    onFinished = {
                        launchState = LaunchState.DASHBOARD
                    }
                )
            }

            LaunchState.DASHBOARD -> {

                LaunchedEffect(Unit) {
                    petsVm.loadPets()
                    logsVm.loadLogs()
                }

                DashboardScaffold(
                    openNotificationsOnLaunch = openNotificationsOnLaunch,
                    onNotificationsOpened = onNotificationsOpened,
                    petsVm = petsVm,
                    logsVm = logsVm,
                    authVm = authVm,
                    profileVm = profileVm,
                    themeVm = themeVm,
                    onRequireLogin = {
                        petsVm.clearPets()
                        logsVm.clearLogs()
                        profileVm.clearUserProfile()
                        chatVm.clearChat()
                        authVm.logout {
                            launchState = LaunchState.LOGIN
                        }
                    }
                )
            }
        }
    }
}
