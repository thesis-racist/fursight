package com.thesis.fursight

import androidx.test.core.app.ActivityScenario
import com.thesis.fursight.feature.calendar.domain.repository.CalendarCareRepository
import com.thesis.fursight.feature.dashboard.domain.repository.UpcomingCareRepository
import com.thesis.fursight.feature.vets.domain.repository.VetClinicRepository
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.koin.core.context.GlobalContext

class AppLaunchInstrumentedTest {
    @Test
    fun mainActivityOpensWithMergedModules() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                assertFalse(activity.isFinishing)
            }
            val koin = GlobalContext.get()
            assertNotNull(koin.get<CalendarCareRepository>())
            assertNotNull(koin.get<UpcomingCareRepository>())
            assertNotNull(koin.get<VetClinicRepository>())
        }
    }
}
