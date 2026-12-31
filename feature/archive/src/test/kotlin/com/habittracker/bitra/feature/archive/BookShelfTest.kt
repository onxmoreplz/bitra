package com.habittracker.bitra.feature.archive

import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.model.DiaryHalf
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
        assertTrue(books.all { it.book == null && it.blank != null })
    }

    @Test
    fun aFewDiariesHaveABlankBookBetweenThem() {
        val halves = listOf(DiaryHalf(2026, 1), DiaryHalf(2026, 2), DiaryHalf(2027, 1))
        val books = shelfBooks(halves, phone)
        assertEquals(halves, books.mapNotNull { it.book })
        assertTrue(books.take(3).all { it.book != null && it.blank != null })
    }

    @Test
    fun manyDiariesLeaveNoRoomForBlankBooks() {
        val halves = (2026..2031).flatMap { listOf(DiaryHalf(it, 1), DiaryHalf(it, 2)) }
        val books = shelfBooks(halves, phone)
        assertEquals(halves, books.map { it.book })
        books.forEach { assertNull(it.blank) }
    }

    @Test
    fun theShelfStopsBeforeTheCabinetOnEveryScreen() {
        listOf(320, 360, 412, 600, 673, 841).forEach { width ->
            val plan = WallPlan(width.dp)
            assertTrue("$width", plan.shelfLength + 8.dp < plan.cabinetLeft)
        }
    }
}
