package com.thesis.fursight.feature.notifications.data.push

import android.app.NotificationChannel
import android.app.NotificationManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.test.platform.app.InstrumentationRegistry
import com.thesis.fursight.R
import org.junit.Assert.assertEquals
import org.junit.Test

class ReminderNotificationTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun test_reminder_uses_the_fursight_logo_and_green() {
        val notification = buildReminderNotification(context, "Time for daily checks", "Log Mittens's checks.", null)

        assertEquals(R.drawable.ic_notification, notification.smallIcon.resId)
        assertEquals(ContextCompat.getColor(context, R.color.fursight_logo_green), notification.color)
        assertEquals("Time for daily checks", NotificationCompat.getContentTitle(notification))
    }

    @Test
    fun test_reminder_can_be_posted() {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel("medical_reminders", "FurSight alerts", NotificationManager.IMPORTANCE_DEFAULT)
        )
        val notification = buildReminderNotification(
            context,
            "Time for Mittens's daily checks",
            "Log appetite, stool and energy to keep your care streak going.",
            null
        )
        // Posted and left in the shade so it can be looked at; a real reminder replaces it.
        manager.notify(PREVIEW_ID, notification)
    }

    private companion object {
        const val PREVIEW_ID = 4242
    }
}
