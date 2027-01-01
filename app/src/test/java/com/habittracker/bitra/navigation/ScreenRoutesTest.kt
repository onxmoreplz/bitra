package com.habittracker.bitra.navigation

import com.habittracker.bitra.core.domain.Screen
import org.junit.Assert.assertEquals
import org.junit.Test

class ScreenRoutesTest {

    @Test
    fun everyScreenHasExactlyOneRoute() {
        assertEquals(Screen.entries.size, ScreenRoutes.size)
        assertEquals(Screen.entries.toSet(), ScreenRoutes.values.toSet())
    }
}
