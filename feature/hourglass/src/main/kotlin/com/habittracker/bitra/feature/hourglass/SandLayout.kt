package com.habittracker.bitra.feature.hourglass

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Path
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** cm 로 적힌 모래의 옆모습을 화면에 놓는다. */
internal class SandLayout(private val scene: StillScene) {
    /** 유리벽에 닿은 윗면의 테두리. 위에서 내려다보므로 납작한 타원이고, 앞쪽이 아래에 온다. */
    fun rim(body: SandBody): Path = Path().also { path ->
        val front = front(body)
        val middle = (front.first() + front.last()) / 2f
        front.first().let { path.moveTo(it.x, it.y) }
        // 앞쪽 테두리를 가운데에 대고 뒤집으면 뒤쪽 테두리다
        front.reversed().map { middle * 2f - it }.forEach { path.lineTo(it.x, it.y) }
        front.reversed().forEach { path.lineTo(it.x, it.y) }
        path.close()
    }

    /** 윗면의 앞쪽 테두리를 왼쪽에서 오른쪽으로 잇는 점들. */
    fun front(body: SandBody): List<Offset> {
        val left = place(body.top.first())
        val right = place(body.top.last())
        val deep = deep(body)
        return (0..RIM_STEPS).map { PI.toFloat() * it / RIM_STEPS }.map { turn ->
            val along = (1f - cos(turn)) / 2f
            left + (right - left) * along + Offset(0f, sin(turn) * deep)
        }
    }

    /** 앞뒤로 뻗은 윗면이 화면에서 차지하는 높이의 반. */
    fun deep(body: SandBody): Float {
        val height = (body.top.first().z + body.top.last().z) / 2f
        return body.depth * scene.cm * scene.flatness(height + GlassShape.MIDDLE)
    }

    /** 윗면을 왼쪽에서 오른쪽으로 [along] (0~1) 만큼 간 자리. */
    fun onTop(body: SandBody, along: Float): Offset {
        val at = along * (body.top.size - 1)
        val i = at.toInt().coerceAtMost(body.top.size - 2)
        return lerp(place(body.top[i]), place(body.top[i + 1]), at - i)
    }

    fun place(point: SandPoint) =
        Offset(scene.centreX + point.x * scene.cm, scene.y(point.z + GlassShape.MIDDLE))

    fun outline(body: SandBody): Path = Path().also { path ->
        body.outline.forEachIndexed { i, point ->
            val at = place(point)
            if (i == 0) path.moveTo(at.x, at.y) else path.lineTo(at.x, at.y)
        }
        path.close()
    }

    private companion object {
        const val RIM_STEPS = 24
    }
}
