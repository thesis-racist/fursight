package com.thesis.fursight

import android.os.Bundle
import android.content.Intent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.thesis.fursight.core.common.permission.FirstRunPermissionRequest
import com.thesis.fursight.core.ui.theme.AppTheme
import com.thesis.fursight.core.ui.theme.ThemeViewModel
import com.thesis.fursight.feature.auth.presentation.screen.AccountPickerScreen
import com.thesis.fursight.feature.auth.presentation.screen.IntroScreen
import com.thesis.fursight.feature.auth.presentation.screen.LoginScreen
import com.thesis.fursight.feature.auth.presentation.state.AuthStartMode
import com.thesis.fursight.feature.auth.presentation.viewmodel.AuthEntryViewModel
import com.thesis.fursight.feature.users.domain.model.AuthProvider
import com.thesis.fursight.feature.auth.presentation.state.EmailAuthStep
import com.thesis.fursight.feature.auth.presentation.viewmodel.AuthViewModel
import com.thesis.fursight.feature.users.presentation.screen.AccountAgreementScreen
import com.thesis.fursight.feature.users.presentation.viewmodel.AccountAgreementViewModel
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
        icon = Icons.Rounded.Home,
        title = "Home",
        subtitle = "Pet care at a glance"
    ),
    Calendar(
        label = "Calendar",
        icon = Icons.Rounded.DateRange,
        title = "Calendar",
        subtitle = "Logs and care history"
    ),
    Pets(
        label = "Pets",
        icon = Icons.Rounded.Pets,
        title = "Pets",
        subtitle = "Manage pet profiles"
    ),
    Vets(
        label = "Vets",
        icon = Icons.Rounded.LocationOn,
        title = "Vets",
        subtitle = "Nearby clinics"
    );
}

private enum class LaunchState {
    SPLASH,
    INTRO,
    PICKER,
    LOGIN,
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
    entryVm: AuthEntryViewModel = koinViewModel(),
    profileVm: ProfileViewModel = koinViewModel(),
    themeVm: ThemeViewModel = koinViewModel(),
    chatVm: ChatbotViewModel = koinViewModel()
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val googleSignInActivity = context as? android.app.Activity
    val isLoggedIn = authVm.isLoggedIn.collectAsState().value
    val agreementVm: AccountAgreementViewModel = koinViewModel()
    val agreementState = agreementVm.state.collectAsState().value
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

    // A newly installed app asks for notifications, location and camera in Android's own
    // prompts right at launch. Null means the saved answer has not loaded yet.
    if (profileVm.permissionSetupDone.collectAsState().value == false) {
        FirstRunPermissionRequest(onFinished = profileVm::markPermissionSetupDone)
    }
    val emailAuthStep =
        authVm.emailAuthStep.collectAsState().value
    val pendingEmailForOtp =
        authVm.pendingEmailForOtp.collectAsState().value
    val pendingLinkingEmail =
        authVm.pendingLinkingEmail.collectAsState().value
    var launchState by remember { mutableStateOf(LaunchState.SPLASH) }
    var loginStartMode by remember { mutableStateOf(AuthStartMode.Login) }
    val splashStartTime = remember { System.currentTimeMillis() }
    val minSplashDuration = 500L
    val entryState = entryVm.entryState.collectAsState().value
    val profile = profileVm.state.collectAsState().value.profile

    // Signed-out users land on the account picker when a profile was remembered, on
    // the intro the very first time, and on the login form otherwise.
    fun signedOutDestination(): LaunchState {
        val entry = entryVm.entryState.value
        return when {
            entry != null && entry.accounts.isNotEmpty() -> LaunchState.PICKER
            entry != null && !entry.introSeen -> LaunchState.INTRO
            else -> LaunchState.LOGIN
        }
    }

    fun returnToSignIn() {
        agreementVm.clear()
        petsVm.clearPets()
        logsVm.clearLogs()
        profileVm.clearUserProfile()
        chatVm.clearChat()
        authVm.logout { launchState = signedOutDestination() }
    }

    LaunchedEffect(launchState, isLoggedIn) {
        if (launchState == LaunchState.DASHBOARD && isLoggedIn) {
            agreementVm.load()
        } else {
            agreementVm.clear()
        }
    }

    fun signInWithPassword(email: String, password: String, rememberMe: Boolean) {
        if (!isLoading) {
            authVm.signIn(
                email = email,
                password = password,
                rememberMe = rememberMe,
                onSuccess = {
                    profileVm.refreshUserProfile {
                        launchState = LaunchState.DASHBOARD
                    }
                },
                onNeedsVerification = {}
            )
        }
    }

    fun signInWithGoogle(rememberMe: Boolean) {
        val activity = googleSignInActivity
        if (!isLoading && activity != null) {
            authVm.signInWithGoogle(
                activity = activity,
                rememberMe = rememberMe,
                onSuccess = { displayName, avatarUrl ->
                    profileVm.saveGoogleUserProfile(
                        displayName = displayName,
                        avatarUrl = avatarUrl
                    ) {
                        launchState = LaunchState.DASHBOARD
                    }
                }
            )
        }
    }

    // Auth errors are rendered inline by the login screen so they stay visible
    // and are announced by TalkBack. Only surface them as a toast once the app
    // has moved past the login screen (for example the dashboard password
    // change, which has no inline form of its own).
    LaunchedEffect(authError) {
        authError?.let {
            if (launchState != LaunchState.LOGIN && launchState != LaunchState.PICKER) {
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

    LaunchedEffect(isSessionChecked, isLoggedIn, entryState) {
        if (launchState == LaunchState.SPLASH && isSessionChecked && entryState != null) {

            val elapsed = System.currentTimeMillis() - splashStartTime
            val remaining = (minSplashDuration - elapsed).coerceAtLeast(0)
            if (remaining > 0) {
                delay(remaining)
            }

            launchState = if (isLoggedIn) LaunchState.DASHBOARD else signedOutDestination()
        }
    }

    // A signed-in user never needs the intro again, and a remembered session is
    // offered on the picker after the next sign-out. Only non-secret identity is
    // kept, and only when the session itself was persisted.
    LaunchedEffect(launchState, profile) {
        if (launchState == LaunchState.DASHBOARD) {
            entryVm.markIntroSeen()
            if (profile != null) {
                entryVm.rememberAccount(
                    userId = profile.id,
                    email = profile.email,
                    displayName = profile.displayName,
                    avatarUrl = profile.avatarUrl,
                    usesGoogle = profile.authProvider == AuthProvider.GOOGLE
                )
            }
        }
    }


    LaunchedEffect(launchState, entryState) {
        if (launchState == LaunchState.PICKER && entryState?.accounts?.isEmpty() == true) {
            launchState = LaunchState.LOGIN
        }
    }

    LaunchedEffect(emailAuthStep) {
        when (emailAuthStep) {
            EmailAuthStep.Complete -> {
                launchState = LaunchState.DASHBOARD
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

    AppTheme(
        themePreference = themePreference,
        systemBarsOverDarkContent = launchState == LaunchState.INTRO
    ) {
        when (launchState) {
            LaunchState.SPLASH -> {

                Box(modifier = Modifier.fillMaxSize())
            }

            LaunchState.INTRO -> {
                IntroScreen(
                    onCreateAccount = {
                        entryVm.markIntroSeen()
                        loginStartMode = AuthStartMode.Register
                        launchState = LaunchState.LOGIN
                    },
                    onHaveAccount = {
                        entryVm.markIntroSeen()
                        loginStartMode = AuthStartMode.Login
                        launchState = LaunchState.LOGIN
                    }
                )
            }

            LaunchState.PICKER -> {
                AccountPickerScreen(
                    accounts = entryState?.accounts.orEmpty(),
                    onPasswordSignIn = { account, password, rememberMe ->
                        signInWithPassword(account.email, password, rememberMe)
                    },
                    onGoogleSignIn = { signInWithGoogle(true) },
                    onForgotPassword = {
                        authVm.clearError()
                        loginStartMode = AuthStartMode.ForgotPassword
                        launchState = LaunchState.LOGIN
                    },
                    onUseAnotherAccount = {
                        authVm.clearError()
                        loginStartMode = AuthStartMode.Login
                        launchState = LaunchState.LOGIN
                    },
                    onRemoveAccount = { account -> entryVm.forgetAccount(account.userId) },
                    authError = authError,
                    isLoading = isLoading,
                    onClearAuthError = { authVm.clearError() }
                )
            }

            LaunchState.LOGIN -> {
                LoginScreen(
                    onLogin = { email, password, rememberMe ->
                        signInWithPassword(email, password, rememberMe)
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
                                        LaunchState.DASHBOARD
                                }
                            }
                        }
                    },
                    onResendOtp = { _ ->
                        authVm.resendRegistrationOtp()
                    },
                    onGoogleSignIn = { rememberMe -> signInWithGoogle(rememberMe) },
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
                            if (success) launchState = LaunchState.DASHBOARD
                        }
                    },
                    pendingLinkingEmail = pendingLinkingEmail,
                    onCancelLinking = { authVm.cancelAccountLinking() },
                    onBackToLoginFromOtp = { authVm.resetEmailAuth() },
                    authError = authError,
                    authNotice = authNotice,
                    resendSecondsRemaining = resendSecondsRemaining,
                    isLoading = isLoading,
                    onClearAuthError = { authVm.clearError() },
                    initialMode = loginStartMode,
                    onBackToAccounts = if (entryState?.accounts?.isNotEmpty() == true) {
                        {
                            authVm.clearError()
                            launchState = LaunchState.PICKER
                        }
                    } else {
                        null
                    }
                )
            }

            LaunchState.DASHBOARD -> {
                if (!isLoggedIn ||
                    agreementState.agreement?.acceptedCurrentTerms != true ||
                    agreementState.agreement?.madeFuriChoice != true
                ) {
                    AccountAgreementScreen(
                        state = agreementState,
                        onRetry = agreementVm::load,
                        onAcceptTerms = agreementVm::acceptTerms,
                        onFuriChoice = agreementVm::setAutomaticFuri,
                        onDeclineTerms = ::returnToSignIn
                    )
                } else {
                    DashboardScaffold(
                        openNotificationsOnLaunch = openNotificationsOnLaunch,
                        onNotificationsOpened = onNotificationsOpened,
                        petsVm = petsVm,
                        logsVm = logsVm,
                        authVm = authVm,
                        profileVm = profileVm,
                        themeVm = themeVm,
                        agreementState = agreementState,
                        onFuriChoice = agreementVm::setAutomaticFuri,
                        onAccountDeleted = {
                            profile?.let { entryVm.forgetAccount(it.id) }
                        },
                        onRequireLogin = ::returnToSignIn
                    )
                }
            }
        }
    }
}
