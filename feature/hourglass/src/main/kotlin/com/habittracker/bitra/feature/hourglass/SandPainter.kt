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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * 검은 모래를 그린다 (2026-12-27 사용자 결정, 베이지에서 바꿈). 알갱이 무늬(타일)를 깔고 그 위에 명암을 얹는다: 빛은 왼쪽 위에서 와 왼쪽 비탈이 밝고 오른쪽이 그늘진다.
 * 떨어지는 줄기는 [SandStream] 이 그린다.
 */
internal class SandPainter(private val scene: StillScene, art: StillArt) {
    private val sand = ShaderBrush(ImageShader(art.grain, TileMode.Repeated, TileMode.Repeated))
    private val radius = GlassShape.RADIUS * scene.cm

    /** 비탈의 명암. 꼭대기에서 오른쪽으로 갈수록 그늘이 깊다. */
    private val slope = Brush.linearGradient(
        0f to Sunlit.copy(alpha = 0.18f),
        0.42f to Sunlit.copy(alpha = 0.07f),
        0.56f to Shade.copy(alpha = 0.10f),
        1f to Shade.copy(alpha = 0.72f),
        start = Offset(scene.centreX - radius, scene.y(0f) - radius),
        end = Offset(scene.centreX + radius, scene.y(0f)),
    )

    /** 위 칸의 명암: 목으로 갈수록, 오른쪽으로 갈수록 어둡다. */
    private val held = Brush.linearGradient(
        0f to Sunlit.copy(alpha = 0.14f),
        0.45f to Shade.copy(alpha = 0.10f),
        1f to Shade.copy(alpha = 0.66f),
        start = Offset(scene.centreX - radius, scene.y(GlassShape.HEIGHT * UPPER_LIGHT)),
        end = Offset(scene.centreX + radius * NECK_SHADE, scene.neck.y),
    )

    /** 위에서 빛을 받는 윗면: 왼쪽이 밝다. */
    private val surface = Brush.horizontalGradient(
        listOf(Sunlit.copy(alpha = 0.26f), Sunlit.copy(alpha = 0.10f)),
        startX = scene.centreX - radius,
        endX = scene.centreX + radius,
    )

    /** 아래 칸에 쌓인 더미. */
    fun DrawScope.drawHeap(share: Float, alpha: Float = 1f) {
        if (share <= 0f) return
        val outline = SandTurn.resting(share)
        val base = outline.first()
        val path = outline.toPath()
        path.addOval(ring(base.x, base.z))
        drawPath(path, sand, alpha)
        drawPath(path, slope, alpha)
        drawPressed(share, path, alpha)
    }

    /** 유리에 눌린 아래쪽. 경계는 앞쪽 유리벽을 따라 휘고, 유리에 닿은 면은 매끈해서 비탈보다 고르게 보인다. */
    private fun DrawScope.drawPressed(share: Float, heap: Path, alpha: Float) {
        val level = SandShape.lowerLevel(share)
        val z = SandShape.rim(level)
        if (z <= SandShape.FLOOR) return
        val rim = ring(SandShape.heapRadius(level, z), z + GlassShape.WALL - GlassShape.MIDDLE)
        val pressed = Path().apply {
            moveTo(rim.left, rim.center.y)
            arcTo(rim, HALF_TURN, -HALF_TURN, false)
            lineTo(rim.right, scene.ledge)
            lineTo(rim.left, scene.ledge)
            close()
        }
        clipPath(heap) {
            drawPath(
                path = pressed,
                brush = Brush.verticalGradient(
                    0f to Shade.copy(alpha = 0.10f),
                    1f to Shade.copy(alpha = 0.42f),
                    startY = rim.center.y,
                    endY = scene.y(0f),
                ),
                alpha = alpha,
            )
        }
    }

    /** 위 칸에 담긴 모래. 내려다보이는 윗면은 밝고, 빠져나가는 가운데는 파여서 어둡다. */
    fun DrawScope.drawHeld(share: Float, alpha: Float = 1f) {
        if (share <= 0f) return
        val level = SandShape.upperLevel(share)
        val top = ring(GlassShape.reach(level), level)
        val body = SandTurn.held(share).toPath()
        body.addOval(top)
        drawPath(body, sand, alpha)
        drawPath(body, held, alpha)
        drawOval(sand, top.topLeft, top.size, alpha)
        drawOval(surface, top.topLeft, top.size, alpha)
        if (top.width <= 0f) return
        translate(top.center.x, top.center.y) {
            drawOval(
                brush = Brush.radialGradient(
                    listOf(Shade.copy(alpha = 0.42f), Color.Transparent),
                    center = Offset(0f, top.height * DIP_SHIFT),
                    radius = top.width * DIP_REACH,
                ),
                topLeft = Offset(-top.width / 2, -top.height / 2),
                size = Size(top.width, top.height),
                alpha = alpha,
            )
        }
    }

    /**
     * [degrees] 만큼 도는 중의 모래. 더미는 조금 기울 때까지 그대로 버티다가 무너지고,
     * 다 돌 무렵에 위 칸의 모양으로 자리 잡는다. 늘 하나는 불투명하게 깔아 유리 속이 비치지 않는다.
     */
    fun DrawScope.drawTurning(share: Float, degrees: Float) {
        val settled = fraction(degrees, SETTLES_FROM, HALF_TURN)
        val holding = 1f - fraction(degrees, HOLDS_UNTIL, GIVES_WAY)
        if (holding < 1f) {
            val before = SandTurn.area(SandTurn.resting(share))
            val after = SandTurn.area(SandTurn.held(share))
            val path = SandTurn.leaning(degrees, before + (after - before) * degrees / HALF_TURN).toPath()
            drawPath(path, sand)
            drawPath(path, Shade, alpha = TURNING_SHADE)
        }
        if (holding > 0f) rotate(degrees, scene.neck) { drawHeap(share, holding) }
        // 유리와 함께 기울여야 마지막 몇 도 동안 모래가 유리 밖으로 비치지 않는다
        if (settled > 0f) rotate(degrees - HALF_TURN, scene.neck) { drawHeld(share, settled) }
    }

    /** 목에서 [z] cm 위에 놓인 반지름 [r] cm 의 원. */
    private fun ring(r: Float, z: Float): Rect {
        val across = abs(r) * scene.cm
        val flat = across * scene.flatness(z + GlassShape.MIDDLE)
        val centre = place(SandPoint(0f, z))
        return Rect(centre.x - across, centre.y - flat, centre.x + across, centre.y + flat)
    }

    private fun place(point: SandPoint) =
        Offset(scene.centreX + point.x * scene.cm, scene.y(point.z + GlassShape.MIDDLE))

    private fun List<SandPoint>.toPath() = Path().also { path ->
        forEachIndexed { i, point ->
            val at = place(point)
            if (i == 0) path.moveTo(at.x, at.y) else path.lineTo(at.x, at.y)
        }
        path.close()
    }

    companion object {
        const val HALF_TURN = 180f

        /** [value] 가 [from] 에서 [to] 로 가는 동안 0 에서 1 이 된다. */
        fun fraction(value: Float, from: Float, to: Float): Float = ((value - from) / (to - from)).coerceIn(0f, 1f)

        private val Sunlit = Color(0xFFFFF0DC)
        private val Shade = Color(0xFF0D0A08)
        private const val UPPER_LIGHT = 0.95f
        private const val NECK_SHADE = 0.55f
        private const val DIP_SHIFT = 0.12f
        private const val DIP_REACH = 0.30f
        private const val HOLDS_UNTIL = 24f
        private const val GIVES_WAY = 52f
        private const val SETTLES_FROM = 156f
        private const val TURNING_SHADE = 0.22f
    }
}

/**
 * 목에서 떨어지는 모래 한 줄기 (2026-12-27 참고 사진): 고르지 않은 가는 줄이 내려올수록 성기어진다.
 * 줄기 그림(`sand_stream.webp`, 위아래로 이어지는 타일)을 아래로 흘려보내고, 꼭대기에 닿은 알갱이가 몇 알 튄다.
 */
internal class SandStream(private val scene: StillScene, art: StillArt) {
    private val zoom = scene.unit / PIXELS_PER_DP
    private val brush = ShaderBrush(ImageShader(art.stream, TileMode.Clamp, TileMode.Repeated))
    private val width = art.stream.width.toFloat()
    private val tile = art.stream.height.toFloat()

    /** [clock] 은 0~1 로 되풀이되고, [head] 는 줄기가 바닥까지 내려온 정도다. */
    fun DrawScope.drawStream(peak: Float, clock: Float, head: Float) {
        val top = scene.neck.y
        val bottom = top + (scene.y(peak) - top) * head
        val slice = (bottom - top) / SLICES
        repeat(SLICES) { i ->
            // 그림 자체를 clock 만큼 내린다: 조각마다 같은 그림의 이어지는 자리를 보인다
            val shift = (clock * tile - slice * i / zoom).mod(tile)
            withTransform({
                translate(scene.centreX - width * zoom / 2, top + slice * i)
                scale(zoom, zoom, Offset.Zero)
                translate(top = shift)
            }) {
                drawRect(
                    brush = brush,
                    topLeft = Offset(0f, -shift),
                    size = Size(width, slice / zoom + SEAM),
                    alpha = 1f - THINS * i / SLICES,
                )
            }
        }
        if (head >= 1f) drawHops(bottom, clock)
    }

    /** 꼭대기에서 튄 알갱이는 비탈을 따라 내려앉는다. */
    private fun DrawScope.drawHops(peak: Float, clock: Float) = repeat(HOPS) { i ->
        val seed = (i + 1) * GOLDEN % 1f
        val hop = (seed + clock * 2) % 1f
        val side = if (i % 2 == 0) 1f else -1f
        val away = side * (HOP_START + hop * (HOP_REACH + seed * HOP_REACH)) * scene.unit
        val up = sin(hop * PI.toFloat()) * HOP_HEIGHT * (HALF + seed) * scene.unit
        val at = Offset(scene.centreX + away, peak - up + abs(away) * SandShape.HEAP)
        drawCircle(Grain, GRAIN * scene.unit, at, alpha = 1f - hop * hop)
    }

    private companion object {
        val Grain = Color(0xFF2B2724)

        /** `render_hourglass_still.py` 의 `stream` 과 같다. */
        const val PIXELS_PER_DP = 3f
        const val SLICES = 14
        const val SEAM = 0.6f
        const val THINS = 0.45f
        const val GRAIN = 0.45f
        const val HOPS = 7
        const val HOP_START = 1.2f
        const val HOP_REACH = 8f
        const val HOP_HEIGHT = 4.5f
        const val HALF = 0.5f
        const val GOLDEN = 0.618034f
    }
}
