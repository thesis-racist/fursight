package com.thesis.fursight.core.common.permission

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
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
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

/** Whether this phone lets FurSight show notifications (the Android 13+ permission and the app's system switch). */
fun notificationsAllowed(context: Context): Boolean =
    NotificationManagerCompat.from(context).areNotificationsEnabled() &&
        (Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED)

/** Whether FurSight may use the phone's location, precise or approximate. */
fun locationAllowed(context: Context): Boolean =
    listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION).any {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }

/** Whether FurSight may use the camera ("Take photo" for pet pictures). */
fun cameraAllowed(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

/** Opens FurSight's page in the phone's app settings, where any permission can be changed. */
fun openAppSettings(context: Context) {
    context.startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
}

/** Opens FurSight's notification settings, where a blocked permission can be turned back on. */
fun openNotificationSettings(context: Context) {
    val intent = if (Build.VERSION.SDK_INT >= 26) {
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    } else {
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
    }
    context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

/**
 * True once the owner has said no and Android will not show the prompt again, so the only way
 * back is the app's settings. Only meaningful after a denial: before the first ask it is also false.
 */
fun permissionBlocked(context: Context, permission: String): Boolean {
    val activity = context.findActivity() ?: return false
    return !ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}


/** What a newly installed FurSight asks for at its first launch, in Android's own prompts. */
fun firstRunPermissions(sdk: Int = Build.VERSION.SDK_INT): Array<String> = buildList {
    if (sdk >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
    add(Manifest.permission.ACCESS_FINE_LOCATION)
    add(Manifest.permission.ACCESS_COARSE_LOCATION)
    add(Manifest.permission.CAMERA)
}.toTypedArray()

/**
 * Shows Android's own permission prompts (notifications, location, camera) right away on the
 * first launch after install (owner decision, 2026-11-13), with no FurSight screen in front.
 * Asked once per install: whatever the owner answers, [onFinished] records it, and each feature
 * still asks again when it is used (Vets for location, Take photo for camera, the bell or the
 * Profile switch for notifications).
 */
@Composable
fun FirstRunPermissionRequest(onFinished: () -> Unit) {
    var asked by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        onFinished()
    }
    LaunchedEffect(Unit) {
        if (!asked) {
            asked = true
            launcher.launch(firstRunPermissions())
        }
    }
}
