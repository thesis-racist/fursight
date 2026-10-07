package com.thesis.fursight.core.common.notifications

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

enum class NotificationPromptState {
    Hidden,
    Rationale,
    PermanentlyDenied
}

class NotificationPermissionUiState(
    val prompt: NotificationPromptState,
    val requestPermission: () -> Unit,
    val dismiss: () -> Unit
)

@Composable
fun rememberNotificationPermissionUiState(
    notificationsEnabled: Boolean,
    remindersEnabled: Boolean
): NotificationPermissionUiState {
    val context = LocalContext.current
    val activity = context as? Activity
    var askedBefore by rememberSaveable { mutableStateOf(false) }
    var deniedOnce by rememberSaveable { mutableStateOf(false) }
    var dismissed by rememberSaveable { mutableStateOf(false) }
    var promptState by rememberSaveable { mutableStateOf(NotificationPromptState.Hidden) }
    val supportsRuntimeNotifications = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    fun isGranted(): Boolean {
        if (!supportsRuntimeNotifications) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun refreshPromptAfterDenial() {
        if (!supportsRuntimeNotifications || isGranted()) {
            promptState = NotificationPromptState.Hidden
            return
        }
        val showRationale = activity?.let {
            ActivityCompat.shouldShowRequestPermissionRationale(
                it,
                Manifest.permission.POST_NOTIFICATIONS
            )
        } ?: true
        promptState = if (showRationale || !askedBefore) {
            NotificationPromptState.Rationale
        } else {
            NotificationPromptState.PermanentlyDenied
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted: Boolean ->
        askedBefore = true
        dismissed = false
        if (granted) {
            promptState = NotificationPromptState.Hidden
        } else {
            deniedOnce = true
            refreshPromptAfterDenial()
        }
    }

    LaunchedEffect(notificationsEnabled, remindersEnabled) {
        if (dismissed) return@LaunchedEffect
        if (
            shouldRequestNotifications(
                sdkSupportsRuntimeNotifications = supportsRuntimeNotifications,
                osPermissionGranted = isGranted(),
                askedBefore = askedBefore,
                notificationsEnabled = notificationsEnabled,
                remindersEnabled = remindersEnabled
            )
        ) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else if (isGranted()) {
            promptState = NotificationPromptState.Hidden
        } else if (deniedOnce) {
            refreshPromptAfterDenial()
        }
    }

    return NotificationPermissionUiState(
        prompt = if (dismissed) NotificationPromptState.Hidden else promptState,
        requestPermission = {
            dismissed = false
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        },
        dismiss = { dismissed = true }
    )
}

// ACTION_APP_NOTIFICATION_SETTINGS/EXTRA_APP_PACKAGE are API 26+ constants
// inlined at compile time (minSdk 24); on API 24-25 the unresolvable action
// throws and runCatching routes to the app-details fallback instead.
@Suppress("InlinedApi")
fun openNotificationSettings(context: android.content.Context) {
    val notificationsIntent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    }
    val fallbackIntent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = android.net.Uri.fromParts("package", context.packageName, null)
    }
    runCatching { context.startActivity(notificationsIntent) }
        .onFailure { runCatching { context.startActivity(fallbackIntent) } }
}