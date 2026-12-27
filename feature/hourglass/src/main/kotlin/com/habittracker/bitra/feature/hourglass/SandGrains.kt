package com.habittracker.bitra.feature.hourglass

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/** 뒤집히는 동안 윗면을 구르는 모래 알갱이. */
internal class SandGrains(private val scene: StillScene, private val layout: SandLayout) {
    /** 흘러내리는 윗면에서 구르는 알갱이. 앞뒤로 흩어져 있고, 몇 알은 튀어 오른다. */
    fun DrawScope.drawRolling(body: SandBody, moment: SlideMoment) {
        if (moment.flow <= 0f) return
        val deep = layout.deep(body)
        repeat(GRAINS) { i ->
            val seed = (i + 1) * GOLDEN % 1f
            val lane = (i + 1) * SILVER % 1f
            val along = (seed + moment.turned / HALF_TURN * (SLOWEST + lane * SPREAD)) % 1f
            val at = layout.onTop(body, along)
            val across = (lane * 2f - 1f) * sqrt(max(0f, 1f - (2f * along - 1f) * (2f * along - 1f)))
            val hop = if (i % HOPS == 0) abs(sin(along * HOP_RATE + seed)) * HOP_HEIGHT * scene.unit else 0f
            drawCircle(
                color = if (i % GLINTS == 0) Glint else Dark,
                radius = (GRAIN + GRAIN * seed) * scene.unit,
                center = Offset(at.x, at.y + across * deep * EDGE - hop),
                alpha = moment.flow,
            )
        }
    }

    private companion object {
        val Dark = Color(0xFF0D0A08)
        val Glint = Color(0xFF8B847B)
        const val GRAINS = 80
        const val GRAIN = 0.35f
        const val GOLDEN = 0.618034f
        const val SILVER = 0.414214f
        const val SLOWEST = 1.6f
        const val SPREAD = 1.8f
        const val EDGE = 0.9f
        const val HOPS = 6
        const val HOP_RATE = 22f
        const val HOP_HEIGHT = 3f
        const val GLINTS = 4
    }
}
