package com.habittracker.bitra.core.data.repository

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.habittracker.bitra.core.data.time.TimeCorrections
import com.habittracker.bitra.core.model.EventBeads
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.MonthDay

@RunWith(RobolectricTestRunner::class)
class PreferencesBirthdayRepositoryTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val corrections = TimeCorrections()

    private fun repository() = PreferencesBirthdayRepository(context, corrections)

    @After
    fun forget() {
        EventBeads.birthday = null
    }

    @Test
    fun theBirthdaySurvivesARestartAndReachesTheBeads() {
        repository().set(MonthDay.of(2, 29))
        assertEquals(1, corrections.count.value)
        EventBeads.birthday = null
        assertEquals(MonthDay.of(2, 29), repository().birthday.value)
        assertEquals(MonthDay.of(2, 29), EventBeads.birthday)
    }

    @Test
    fun aDeletedBirthdayIsForgotten() {
        repository().set(MonthDay.of(8, 20))
        repository().set(null)
        assertNull(repository().birthday.value)
        assertNull(EventBeads.birthday)
    }
}
