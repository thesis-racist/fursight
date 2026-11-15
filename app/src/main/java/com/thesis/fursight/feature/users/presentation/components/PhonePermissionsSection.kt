package com.thesis.fursight.feature.users.presentation.components

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.thesis.fursight.core.common.permission.cameraAllowed
import com.thesis.fursight.core.common.permission.locationAllowed
import com.thesis.fursight.core.common.permission.openAppSettings
import com.thesis.fursight.core.common.permission.permissionBlocked

/**
 * Camera and Location switches that show what the phone really allows (owner decision,
 * 2026-11-13). Switching one on asks Android, or opens FurSight's app settings when Android
 * will not ask again. Switching one off opens the app settings too: Android does not let an
 * app take back a permission it was given. The switches refresh whenever the owner comes back.
 */
@Composable
internal fun PhonePermissionsSection() {
    val context = LocalContext.current
    var camera by remember { mutableStateOf(cameraAllowed(context)) }
    var location by remember { mutableStateOf(locationAllowed(context)) }
    LifecycleResumeEffect(Unit) {
        camera = cameraAllowed(context)
        location = locationAllowed(context)
        onPauseOrDispose { }
    }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        camera = cameraAllowed(context)
        if (!granted && permissionBlocked(context, Manifest.permission.CAMERA)) openAppSettings(context)
    }
    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        location = locationAllowed(context)
        if (!location && permissionBlocked(context, Manifest.permission.ACCESS_FINE_LOCATION)) {
            openAppSettings(context)
        }
    }

    ProfileSectionCard(
        title = "Phone permissions",
        subtitle = "What FurSight may use on this phone"
    ) {
        PreferenceToggleRow(
            title = "Camera",
            subtitle = if (camera) "Allowed · take pet photos in the app" else "Off · needed to take pet photos",
            checked = camera,
            onCheckedChange = { turnOn ->
                if (turnOn) cameraLauncher.launch(Manifest.permission.CAMERA) else openAppSettings(context)
            }
        )

        PreferenceDivider()

        PreferenceToggleRow(
            title = "Location",
            subtitle = if (location) "Allowed · find vets near you" else "Off · needed to find nearby vets",
            checked = location,
            onCheckedChange = { turnOn ->
                if (turnOn) {
                    locationLauncher.launch(
                        arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                    )
                } else {
                    openAppSettings(context)
                }
            }
        )
    }
}
