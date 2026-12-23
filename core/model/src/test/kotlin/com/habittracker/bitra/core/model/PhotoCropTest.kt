package com.habittracker.bitra.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class PhotoCropTest {

    @Test
    fun aWidePhotoKeepsItsFullHeightAndTheMiddle() {
        assertEquals(PhotoWindow(500f, 0f, 1000f, 1000f), PhotoCrop().window(2000, 1000))
    }

    @Test
    fun aTallPhotoKeepsItsFullWidth() {
        assertEquals(PhotoWindow(0f, 600f, 800f, 800f), PhotoCrop().window(800, 2000))
    }

    @Test
    fun draggingRightShowsMoreOfTheLeftSide() {
        val crop = PhotoCrop().adjusted(2000, 1000, panX = 0.3f, panY = 0f, zoomBy = 1f)
        assertEquals(200f, crop.window(2000, 1000).left, TOLERANCE)
    }

    @Test
    fun draggingPastTheEdgeStopsThereAndComesStraightBack() {
        val edge = PhotoCrop().adjusted(2000, 1000, panX = 9f, panY = 9f, zoomBy = 1f)
        assertEquals(0f, edge.window(2000, 1000).left, TOLERANCE)
        val back = edge.adjusted(2000, 1000, panX = -0.25f, panY = 0f, zoomBy = 1f)
        assertEquals(250f, back.window(2000, 1000).left, TOLERANCE)
    }

    @Test
    fun zoomStaysBetweenCoveringTheFrameAndTheLimit() {
        assertEquals(1f, PhotoCrop().adjusted(800, 1000, 0f, 0f, zoomBy = 0.2f).zoom, TOLERANCE)
        assertEquals(PhotoCrop.MAX_ZOOM, PhotoCrop().adjusted(800, 1000, 0f, 0f, zoomBy = 99f).zoom, TOLERANCE)
    }

    private companion object {
        const val TOLERANCE = 0.01f
    }
}
