package com.habittracker.bitra.feature.hourglass

import androidx.compose.ui.geometry.Size
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StillSceneTest {
    /** 렌더링 스크립트가 재어 준 자리와 같아야 모래가 유리 안에 맞는다 (412x915dp). */
    @Test
    fun heightsMatchTheRenderedPicture() {
        val scene = StillScene(Size(412f, 915f), density = 1f)
        assertFalse(scene.wide)
        assertEquals(734f, scene.ledge, 0.1f)
        assertEquals(264f, scene.centreX, 0.1f)
        assertEquals(498.8f, scene.neck.y, 0.5f)
        assertEquals(288.9f, scene.y(GlassShape.HEIGHT), 0.5f)
    }

    /** 담은 모래의 꼭대기: 25분이면 유리 바닥 위 모래가 4.3cm 쌓인다. */
    @Test
    fun theHeapStandsOnTheGlassFloor() {
        val scene = StillScene(Size(412f, 915f), density = 1f)
        assertEquals(4.3f, SandShape.peak(25f / 60f), 0.05f)
        assertEquals(636.5f, scene.y(SandShape.peak(25f / 60f)), 1f)
    }

    @Test
    fun anUnfoldedScreenUsesTheWidePicture() = assertTrue(StillScene(Size(673f, 841f), density = 1f).wide)

    /** 작은 폰과 분할 화면에서도 모래시계가 오른쪽으로 잘리지 않는다. */
    @Test
    fun theGlassFitsNarrowScreens() {
        listOf(Size(320f, 640f), Size(360f, 800f), Size(412f, 460f), Size(1280f, 800f)).forEach { size ->
            val scene = StillScene(size, density = 1f)
            assertTrue("$size", scene.centreX + GlassShape.outside(GlassShape.REACH / 2) * scene.cm < size.width)
            assertTrue("$size", scene.y(GlassShape.HEIGHT) > 0f)
        }
    }
}
