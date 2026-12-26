package com.habittracker.bitra.feature.hourglass

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * 모래를 그린다. 알갱이 무늬(타일)를 깔고 그 위에 명암을 얹는다:
 * 둥근 유리 안이라 양옆이 어둡고, 빛은 왼쪽 위에서 온다.
 */
internal class SandPainter(private val scene: StillScene, grain: ImageBitmap) {
    private val sand = ShaderBrush(ImageShader(grain, TileMode.Repeated, TileMode.Repeated))
    private val tile = grain.height.toFloat()
    private val radius = GlassShape.outside(GlassShape.REACH / 2) * scene.cm
    private val round = Brush.horizontalGradient(
        0f to Color.Black.copy(alpha = 0.40f),
        0.22f to Color.Black.copy(alpha = 0.04f),
        0.45f to Color.Transparent,
        0.78f to Color.Black.copy(alpha = 0.12f),
        1f to Color.Black.copy(alpha = 0.46f),
        startX = scene.centreX - radius,
        endX = scene.centreX + radius,
    )
    private val lit = Color(0xFFFFE9D2).copy(alpha = 0.16f)

    /** 위 칸은 좁아질수록 빛이 덜 든다. */
    private val deep = Brush.verticalGradient(
        listOf(Color.Black.copy(alpha = 0.04f), Color.Black.copy(alpha = 0.28f)),
        startY = scene.y(GlassShape.MIDDLE * UPPER_HALF),
        endY = scene.neck.y,
    )

    /** 위에서 빛을 받는 윗면: 왼쪽이 밝다. */
    private val top = Brush.horizontalGradient(
        listOf(Color(0xFFFFE9D2).copy(alpha = 0.24f), Color(0xFFFFE9D2).copy(alpha = 0.10f)),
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
        drawSand(path, alpha)
        drawPressed(share, path, alpha)
        val peak = place(SandPoint(0f, outline.maxOf { it.z }))
        // 빛을 받는 왼쪽 비탈
        drawPath(
            path = path,
            brush = Brush.radialGradient(
                listOf(lit, Color.Transparent),
                center = peak + Offset(-radius * LIT_SHIFT, radius * LIT_SHIFT / 2),
                radius = radius * LIT_REACH,
            ),
            alpha = alpha,
        )
    }

    /** 유리에 닿아 눌린 아래쪽은 비탈보다 어둡다. 경계는 앞쪽 유리벽을 따라 휘어 더미가 둥글어 보인다. */
    private fun DrawScope.drawPressed(share: Float, heap: Path, alpha: Float) {
        val level = SandShape.lowerLevel(share)
        if (level <= SandShape.FLOOR) return
        val z = level + GlassShape.WALL - GlassShape.MIDDLE
        val rim = ring(SandShape.heapRadius(level, level), z)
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
                    listOf(Color.Black.copy(alpha = 0.08f), Color.Black.copy(alpha = 0.24f)),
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
        val outline = SandTurn.held(share)
        val rim = SandPoint(-outline.maxOf { it.x }, SandShape.upperLevel(share))
        val surface = ring(GlassShape.reach(rim.z), rim.z)
        val body = outline.toPath()
        body.addOval(surface)
        body.addPath(throat())
        drawSand(body, alpha)
        drawPath(body, deep, alpha)
        drawOval(sand, surface.topLeft, surface.size, alpha)
        drawOval(top, surface.topLeft, surface.size, alpha)
        if (surface.width <= 0f) return
        translate(surface.center.x, surface.center.y) {
            drawOval(
                brush = Brush.radialGradient(
                    listOf(Color.Black.copy(alpha = 0.34f), Color.Transparent),
                    center = Offset(0f, surface.height * DIP_SHIFT),
                    radius = surface.width * DIP_REACH,
                ),
                topLeft = Offset(-surface.width / 2, -surface.height / 2),
                size = surface.size,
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
            drawSand(SandTurn.leaning(degrees, before + (after - before) * degrees / HALF_TURN).toPath(), 1f)
        }
        if (holding > 0f) rotate(degrees, scene.neck) { drawHeap(share, holding) }
        // 유리와 함께 기울여야 마지막 몇 도 동안 모래가 유리 밖으로 비치지 않는다
        if (settled > 0f) rotate(degrees - HALF_TURN, scene.neck) { drawHeld(share, settled) }
    }

    /**
     * 목에서 떨어지는 한 줄기. [clock] 은 0~1 로 되풀이되고, [head] 는 줄기가 바닥까지 내려온 정도다.
     * 줄기 둘레와 꼭대기에 흩어진 알갱이가 함께 움직인다.
     */
    fun DrawScope.drawStream(peak: Float, clock: Float, head: Float) {
        val top = scene.neck.y + scene.cm * STREAM_BELOW
        val bottom = top + (scene.y(peak) - top) * head
        val half = STREAM_HALF * scene.unit
        clipRect(scene.centreX - half, top, scene.centreX + half, bottom) {
            val run = tile * STREAM_TILES
            translate(top = clock * run) {
                drawRect(sand, Offset(scene.centreX - half, top - run), Size(half * 2, bottom - top + run))
            }
        }
        repeat(LOOSE) { i ->
            val seed = i * GOLDEN % 1f
            val fall = (seed + clock * (1 + i % 2)) % 1f
            val side = if (i % 2 == 0) 1f else -1f
            val y = top + (bottom - top) * fall * fall
            drawCircle(Grain, GRAIN * scene.unit, Offset(scene.centreX + side * half * (1f + seed), y))
        }
        if (head < 1f) return
        repeat(HOPS) { i ->
            val seed = (i + 1) * GOLDEN % 1f
            val hop = (seed + clock * 2) % 1f
            val side = if (i % 2 == 0) 1f else -1f
            val away = side * (HOP_START + hop * (HOP_REACH + seed * HOP_REACH)) * scene.unit
            val up = sin(hop * PI.toFloat()) * HOP_HEIGHT * (HALF + seed) * scene.unit
            // 꼭대기에서 튄 알갱이는 비탈을 따라 내려앉는다
            val slope = abs(away) * SandShape.HEAP
            val at = Offset(scene.centreX + away, bottom - up + slope)
            drawCircle(Grain, GRAIN * scene.unit, at, alpha = 1f - hop * hop)
        }
    }

    /** 목을 지나며 가늘어져 줄기로 이어지는 자리. */
    private fun throat() = Path().apply {
        val wide = GlassShape.reach(0f) * scene.cm
        val thin = STREAM_HALF * scene.unit
        val end = scene.neck.y + THROAT * scene.cm
        moveTo(scene.centreX - wide, scene.neck.y)
        quadraticTo(scene.centreX - thin, scene.neck.y + THROAT * HALF * scene.cm, scene.centreX - thin, end)
        lineTo(scene.centreX + thin, end)
        quadraticTo(scene.centreX + thin, scene.neck.y + THROAT * HALF * scene.cm, scene.centreX + wide, scene.neck.y)
        close()
    }

    private fun DrawScope.drawSand(path: Path, alpha: Float) {
        drawPath(path, sand, alpha)
        drawPath(path, round, alpha)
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

        private val Grain = Color(0xFF4A3C32)
        private const val LIT_SHIFT = 0.35f
        private const val LIT_REACH = 0.9f
        private const val DIP_SHIFT = 0.12f
        private const val DIP_REACH = 0.30f
        private const val HOLDS_UNTIL = 24f
        private const val GIVES_WAY = 52f
        private const val SETTLES_FROM = 156f
        private const val STREAM_HALF = 0.85f
        private const val STREAM_BELOW = 0.5f
        private const val STREAM_TILES = 3
        private const val GRAIN = 0.42f
        private const val THROAT = 0.7f
        private const val UPPER_HALF = 1.6f
        private const val LOOSE = 9
        private const val HOPS = 7
        private const val HOP_START = 1.5f
        private const val HOP_REACH = 9f
        private const val HOP_HEIGHT = 5f
        private const val HALF = 0.5f
        private const val GOLDEN = 0.618034f
    }
}
