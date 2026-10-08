package com.thesis.fursight.core.common.notifications

import androidx.lifecycle.Lifecycle

/**
 * Process-level visibility flag for the single-activity, single-process app.
 *
 * Data-only pushes reach [FurSightMessagingService] in every app state. When
 * the app is visible the user is already inside the product, so the tray
 * notification is suppressed rather than re-announcing something the user can
 * see; backgrounded, minimized, and killed states keep the normal tray post.
 * ON_START/ON_STOP track visibility (minimization and lock screen both stop),
 * not interaction, so a temporarily paused app still counts as foreground.
 */
object AppForegroundState {

    @Volatile
    var isInForeground: Boolean = false
        private set

    fun onLifecycleEvent(event: Lifecycle.Event) {
        when (event) {
            Lifecycle.Event.ON_START -> isInForeground = true
            Lifecycle.Event.ON_STOP,
            Lifecycle.Event.ON_DESTROY -> isInForeground = false
            else -> Unit
        }
    }
}
