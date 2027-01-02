package com.habittracker.bitra.feature.hourglass

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import kotlin.math.max

/**
 * 연한 모래를 그린다 (2027-01-02 사용자 요청, 2026-12-27 의 검은 모래를 바꿈). 알갱이 무늬(타일)를 깔고 그 위에 명암을 얹는다: 빛은 왼쪽 위에서 와 왼쪽 비탈이 밝고 오른쪽이 그늘진다.
 * 쌓인 더미, 도는 중의 모래, 위 칸에 담긴 모래를 모두 [drawSand] 하나로 그려 모양도 명암도 끊기지 않는다.
 * 떨어지는 줄기는 [SandStream] 이 그린다.
 */
internal class SandPainter(private val scene: StillScene, art: StillArt) {
    private val sand = ShaderBrush(ImageShader(art.grain, TileMode.Repeated, TileMode.Repeated))
    private val radius = GlassShape.RADIUS * scene.cm
    private val layout = SandLayout(scene)
    private val grains = SandGrains(scene, layout)
    private var slope = Offset.Zero to slopeAt(Offset.Zero)

    /** 위 칸의 명암: 목으로 갈수록, 오른쪽으로 갈수록 어둡다. */
    private val held = Brush.linearGradient(
        0f to Sunlit.copy(alpha = 0.22f),
        0.45f to Shade.copy(alpha = 0.08f),
        1f to Shade.copy(alpha = 0.44f),
        start = Offset(scene.centreX - radius, scene.y(GlassShape.HEIGHT * UPPER_LIGHT)),
        end = Offset(scene.centreX + radius * NECK_SHADE, scene.neck.y),
    )

    /** 위에서 빛을 받는 윗면: 왼쪽이 밝다. */
    private val surface = Brush.horizontalGradient(
        listOf(Sunlit.copy(alpha = 0.40f), Sunlit.copy(alpha = 0.12f)),
        startX = scene.centreX - radius,
        endX = scene.centreX + radius,
    )

    /** 아래 칸에 쌓인 더미. */
    fun DrawScope.drawHeap(share: Float) {
        if (share > 0f) SandTurn.resting(share)?.let { drawSand(it, SandSlide.Resting) }
    }

    /** 위 칸에 담긴 모래. 내려다보이는 윗면은 밝고, 빠져나가는 가운데는 파여서 어둡다. */
    fun DrawScope.drawHeld(share: Float) {
        if (share > 0f) SandTurn.held(share)?.let { drawSand(it, SandSlide.Held) }
    }

    /** 뒤집히는 중의 모래. */
    fun DrawScope.drawTurning(turn: SandTurn, moment: SlideMoment) {
        val body = turn.at(moment) ?: return
        drawSand(body, moment)
        with(grains) { drawRolling(body, moment) }
    }

    private fun DrawScope.drawSand(body: SandBody, moment: SlideMoment) {
        val rim = layout.rim(body)
        val whole = Path().apply {
            addPath(layout.outline(body))
            addPath(rim)
        }
        val upper = fraction(moment.turned, POURS_FROM, HALF_TURN)
        drawPath(whole, Ink)
        // 빨리 도는 동안에는 알갱이가 뭉개져 보인다
        drawPath(whole, sand, alpha = 1f - BLURS * moment.speed)
        if (upper < 1f) drawResting(body, whole, 1f - upper)
        if (upper > 0f) {
            drawPath(whole, held, alpha = upper)
            drawPath(rim, sand, alpha = upper)
        }
        drawPath(rim, surface, alpha = fraction(moment.turned, LIES_FROM, LIES_TO))
        if (upper > 0f) drawDip(rim.getBounds(), upper)
    }

    /** 쌓인 모래의 명암. 유리에 눌린 앞쪽은 매끈해서 비탈보다 고르게 어둡고, 경계는 앞쪽 유리벽을 따라 휜다. */
    private fun DrawScope.drawResting(body: SandBody, whole: Path, alpha: Float) {
        val left = layout.place(body.top.first())
        val right = layout.place(body.top.last())
        val middle = (left + right) / 2f
        val foot = Offset(middle.x, layout.place(body.outline.minBy { it.z }).y)
        if (slope.first != foot) slope = foot to slopeAt(foot)
        drawPath(whole, slope.second, alpha = alpha)
        val pressed = Path().apply {
            moveTo(left.x - size.width, left.y)
            layout.front(body).forEach { lineTo(it.x, it.y) }
            lineTo(right.x + size.width, right.y)
            lineTo(right.x + size.width, size.height)
            lineTo(left.x - size.width, size.height)
            close()
        }
        clipPath(whole) {
            drawPath(
                path = pressed,
                brush = Brush.verticalGradient(
                    0f to Shade.copy(alpha = 0.06f),
                    1f to Shade.copy(alpha = 0.26f),
                    startY = middle.y,
                    endY = max(foot.y, middle.y + 1f),
                ),
                alpha = alpha,
            )
        }
    }

    /** 빠져나가는 가운데가 파인 그늘. */
    private fun DrawScope.drawDip(top: Rect, alpha: Float) {
        if (top.width <= 0f) return
        translate(top.center.x, top.center.y) {
            drawOval(
                brush = Brush.radialGradient(
                    listOf(Shade.copy(alpha = 0.30f), Color.Transparent),
                    center = Offset(0f, top.height * DIP_SHIFT),
                    radius = top.width * DIP_REACH,
                ),
                topLeft = Offset(-top.width / 2, -top.height / 2),
                size = Size(top.width, top.height),
                alpha = alpha,
            )
        }
    }

    /** 비탈의 명암. 꼭대기에서 오른쪽으로 갈수록 그늘이 깊다. [at] 은 더미 바닥의 가운데다. */
    private fun slopeAt(at: Offset): Brush = Brush.linearGradient(
        0f to Sunlit.copy(alpha = 0.34f),
        LIT_UNTIL to Sunlit.copy(alpha = 0.10f),
        SHADED_FROM to Shade.copy(alpha = 0.08f),
        1f to Shade.copy(alpha = 0.48f),
        start = Offset(at.x - radius, at.y - radius),
        end = Offset(at.x + radius, at.y),
    )

    companion object {
        /** [value] 가 [from] 에서 [to] 로 가는 동안 0 에서 1 이 된다. */
        fun fraction(value: Float, from: Float, to: Float): Float = ((value - from) / (to - from)).coerceIn(0f, 1f)

        private val Sunlit = Color(0xFFFFF0DC)
        private val Shade = Color(0xFF6B4E32)

        /** 알갱이 무늬의 평균색. */
        private val Ink = Color(0xFFD2BA9E)
        private const val LIT_UNTIL = 0.42f
        private const val SHADED_FROM = 0.56f
        private const val BLURS = 0.7f
        private const val UPPER_LIGHT = 0.95f
        private const val NECK_SHADE = 0.55f
        private const val DIP_SHIFT = 0.12f
        private const val DIP_REACH = 0.30f

        /** 유리가 이만큼 돌면 윗면이 한 장으로 펴져 보이고, 이만큼 돌면 위 칸의 명암으로 넘어간다. */
        private const val LIES_FROM = 30f
        private const val LIES_TO = 75f
        private const val POURS_FROM = 125f
    }
}
