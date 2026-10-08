package com.thesis.fursight.core.common.notifications

import androidx.lifecycle.Lifecycle
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AppForegroundStateTest {

    @Before
    fun resetToBackground() {
        AppForegroundState.onLifecycleEvent(Lifecycle.Event.ON_STOP)
    }

    @After
    fun tearDown() {
        AppForegroundState.onLifecycleEvent(Lifecycle.Event.ON_STOP)
    }

    @Test
    fun `starts in background so the first push is not suppressed`() {
        assertFalse(AppForegroundState.isInForeground)
    }

    @Test
    fun `on start marks app foreground and suppresses pushes`() {
        AppForegroundState.onLifecycleEvent(Lifecycle.Event.ON_START)
        assertTrue(AppForegroundState.isInForeground)
    }

    @Test
    fun `on stop marks app background so pushes fire`() {
        AppForegroundState.onLifecycleEvent(Lifecycle.Event.ON_START)
        AppForegroundState.onLifecycleEvent(Lifecycle.Event.ON_STOP)
        assertFalse(AppForegroundState.isInForeground)
    }

    @Test
    fun `resume and pause do not change visibility state`() {
        AppForegroundState.onLifecycleEvent(Lifecycle.Event.ON_RESUME)
        assertFalse(AppForegroundState.isInForeground)

        AppForegroundState.onLifecycleEvent(Lifecycle.Event.ON_START)
        AppForegroundState.onLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        assertTrue(AppForegroundState.isInForeground)
    }

    @Test
    fun `on destroy marks app background`() {
        AppForegroundState.onLifecycleEvent(Lifecycle.Event.ON_START)
        AppForegroundState.onLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        assertFalse(AppForegroundState.isInForeground)
    }
}
