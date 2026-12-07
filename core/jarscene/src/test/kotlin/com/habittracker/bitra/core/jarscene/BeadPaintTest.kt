package com.habittracker.bitra.core.jarscene

import com.habittracker.bitra.core.model.BeadColor
import org.junit.Assert.assertEquals
import org.junit.Test

class BeadPaintTest {

    @Test
    fun versionRisesOnlyWhenColorsActuallyChange() {
        val paint = BeadPaint(listOf(BeadColor.WOOD))
        val start = paint.version
        paint.colors = listOf(BeadColor.WOOD)
        assertEquals("같은 색이면 다시 칠하지 않는다", start, paint.version)
        paint.colors = listOf(BeadColor.WOOD, BeadColor.WHITE)
        assertEquals(start + 1, paint.version)
    }

    @Test
    fun beadsPastTheListTakeTheLastColor() {
        val paint = BeadPaint(listOf(BeadColor.WOOD, BeadColor.WHITE))
        assertEquals(BeadColor.WHITE, paint.colorAt(5))
        assertEquals(BeadColor.WHITE, BeadPaint().colorAt(0))
    }
}
