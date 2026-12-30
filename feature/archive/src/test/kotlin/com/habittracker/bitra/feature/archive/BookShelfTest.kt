package com.habittracker.bitra.feature.archive

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BookShelfTest {
    private val phone = 118f

    @Test
    fun aShelfWithoutDiariesIsFullOfBlankBooks() {
        val books = shelfBooks(emptyList(), phone)
        assertTrue(books.size >= 8)
        assertTrue(books.all { it.year == null && it.blank != null })
    }

    @Test
    fun aFewDiariesHaveABlankBookBetweenThem() {
        val books = shelfBooks(listOf(2026, 2027, 2028), phone)
        assertEquals(listOf(2026, 2027, 2028), books.mapNotNull { it.year })
        assertTrue(books.take(3).all { it.year != null && it.blank != null })
    }

    @Test
    fun manyDiariesLeaveNoRoomForBlankBooks() {
        val years = (2026..2036).toList()
        val books = shelfBooks(years, phone)
        assertEquals(years, books.map { it.year })
        books.forEach { assertNull(it.blank) }
    }

    @Test
    fun theLeftWallStopsBeforeTheCabinetOnEveryScreen() {
        listOf(320, 360, 412, 600, 673, 841).forEach { width ->
            val plan = WallPlan(width.dp)
            assertTrue("$width", plan.start < plan.leftWall)
            assertTrue("$width", plan.shelfLength < plan.cabinetLeft + plan.cabinetWidth * 0.06f)
            assertTrue("$width", plan.cabinetLeft + plan.cabinetWidth < width.dp)
        }
    }
}
