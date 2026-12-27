package com.habittracker.bitra.feature.habitdetail

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.model.JarSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 화면 높이에 맞춰 벽감과 여백을 나누는 규칙. */
class NicheMetricsTest {

    private val phone = NicheMetrics(412.dp)
    private val unfolded = NicheMetrics(700.dp)

    @Test
    fun everyPartFillsTheRoomExactly() {
        listOf(phone, unfolded).forEach { metrics ->
            (300..1_000 step 50).forEach { room ->
                val fit = metrics.fit(room.dp)
                assertTrue("$room", fit.gap + fit.niche + fit.captionGap <= room.dp + Slack)
            }
        }
    }

    @Test
    fun aLowScreenKeepsRoomForTheTallestJar() {
        val fit = phone.fit(room = 100.dp)
        assertTrue(fit.niche > phone.jarHeight(JarSize.LARGE) + phone.at(NicheArt.JAR_FLOOR))
        // 늘이고 줄이지 않는 위아래 자리보다는 높아야 벽을 셋으로 나눌 수 있다
        assertTrue(fit.niche > phone.at(NicheArt.CROWN + NicheArt.FOOT))
        assertEquals(0.dp, fit.captionGap)
    }

    @Test
    fun theNicheGrowsWithTheScreenAndThenStops() {
        val heights = (250..900 step 50).map { phone.fit(it.dp).niche }
        assertEquals(heights.sorted(), heights)
        assertNear(phone.at(phone.kind.opening.tallest), heights.last())
        // 그다음부터 남는 높이는 여백이 가진다
        assertTrue(phone.fit(900.dp).gap > phone.fit(600.dp).gap)
    }

    @Test
    fun theWidePictureStartsAtAnUnfoldedWidth() {
        assertEquals(412f, NicheMetrics(480.dp).kind.width)
        assertEquals(700f, NicheMetrics(600.dp).kind.width)
    }

    @Test
    fun theBeadSeatStaysBetweenTheJarAndTheWall() {
        listOf(phone, unfolded).forEach { metrics ->
            JarSize.entries.forEach { size ->
                val spots = metrics.kind.spots
                val pile = metrics.beadDiameter(size) * BEADS_ACROSS / 2
                val seat = metrics.at(spots.seatX)
                val jarEdge = metrics.at(spots.jarX) + metrics.jarHeight(size) * JAR_HALF_WIDTH
                assertTrue("$size", seat - pile > jarEdge)
                assertTrue("$size", seat + pile < metrics.at(spots.innerRight) + Slack)
            }
        }
    }

    private fun assertNear(expected: Dp, actual: Dp) = assertEquals(expected.value, actual.value, 0.1f)

    private companion object {
        val Slack = 0.1.dp

        /** 구슬 더미의 가장 넓은 줄. */
        const val BEADS_ACROSS = 3

        /** 병의 반폭 ÷ 보이는 높이. */
        const val JAR_HALF_WIDTH = 0.27f
    }
}
