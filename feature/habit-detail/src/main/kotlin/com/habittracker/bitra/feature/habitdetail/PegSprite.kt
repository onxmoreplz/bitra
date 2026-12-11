package com.habittracker.bitra.feature.habitdetail

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * 판의 홈에 놓인 흰 원목 구슬 한 알을 미리 그린 그림 (2026-12-11 시안 "연 보기": 막대가 아니라 홈에 앉은 나무 구슬).
 * 그림자까지 포함하고, [anchor]가 홈 중심이다.
 *
 * 구슬은 위에서 본 구로 보고 픽셀마다 법선을 구해 칠한다 (왼쪽 위 빛의 면 음영·부드러운 반사·홈 쪽 그늘·나뭇결).
 * 날마다 그리면 무거우므로 판 크기마다 몇 장만 만들어 날짜마다 돌려 쓴다. 단위는 판 단위([YearBoardGrid]).
 */
internal class PegSprite(val image: ImageBitmap, val anchor: Offset) {

    companion object {
        /** 나뭇결·색이 조금씩 다른 [VARIANTS]장. 날짜마다 번갈아 쓴다. */
        fun createSet(pixelsPerUnit: Float): List<PegSprite> =
            List(VARIANTS) { create(pixelsPerUnit, seed = it) }

        fun create(pixelsPerUnit: Float, seed: Int): PegSprite {
            val width = ceil((SPRITE_MAX - SPRITE_MIN) * pixelsPerUnit).toInt()
            val height = width
            val anchor = Offset(-SPRITE_MIN * pixelsPerUnit, -SPRITE_MIN * pixelsPerUnit)
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawShadow(canvas, anchor, pixelsPerUnit, SOFT)
            drawShadow(canvas, anchor, pixelsPerUnit, SHARP)
            val ball = BeadBall(Random(seed + SEED_BASE))
            val pixels = IntArray(width * height) { index ->
                ball.pixel(
                    x = ((index % width - anchor.x) / pixelsPerUnit).toDouble(),
                    y = ((index / width - anchor.y) / pixelsPerUnit).toDouble(),
                    pixelSize = 1.0 / pixelsPerUnit,
                )
            }
            canvas.drawBitmap(Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888), 0f, 0f, null)
            return PegSprite(bitmap.asImageBitmap(), anchor)
        }

        /** 구슬 아래 오른쪽으로 드리우는 그림자. 흐리게 번진 층과 또렷한 층을 겹친다. */
        private fun drawShadow(canvas: Canvas, anchor: Offset, ppu: Float, layer: ShadowLayer) {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = SHADOW_COLOR
                alpha = (layer.opacity * FULL_ALPHA).toInt()
                // BlurMaskFilter 반지름 → 가우스 시그마 변환 (시그마 = 0.57735 × 반지름 + 0.5)
                maskFilter = BlurMaskFilter(layer.blur * ppu / BLUR_SIGMA_PER_RADIUS, BlurMaskFilter.Blur.NORMAL)
            }
            canvas.drawCircle(anchor.x + layer.dx * ppu, anchor.y + layer.dy * ppu, layer.radius * ppu, paint)
        }

        const val VARIANTS = 4
        private const val SEED_BASE = 7
        private const val SPRITE_MIN = -12f
        private const val SPRITE_MAX = 15f
        private const val SHADOW_COLOR = 0xFF3A2814.toInt()
        private const val BLUR_SIGMA_PER_RADIUS = 0.57735f
        private const val FULL_ALPHA = 255f
        private val SOFT = ShadowLayer(dx = 2.0f, dy = 2.4f, radius = 4.8f, blur = 3.0f, opacity = 0.36f)
        private val SHARP = ShadowLayer(dx = 0.9f, dy = 1.1f, radius = 4.6f, blur = 0.8f, opacity = 0.38f)
    }

    private class ShadowLayer(val dx: Float, val dy: Float, val radius: Float, val blur: Float, val opacity: Float)
}

/** 구슬 표면 한 점의 색. 홈 안에 앉아 있어 살짝 위·왼쪽으로 솟고, 빛은 왼쪽 위에서 온다. */
private class BeadBall(random: Random) {
    private val phases = DoubleArray(PHASE_COUNT) { random.nextDouble() * FULL_TURN }
    private val tone = (random.nextDouble() * 2 - 1) * TONE_RANGE
    private val axisAngle = random.nextDouble() * PI

    /** (x, y) 홈 중심 기준 판 단위 지점의 색. 구슬 밖이면 투명. 가장자리는 한 픽셀 폭으로 부드럽게. */
    fun pixel(x: Double, y: Double, pixelSize: Double): Int {
        val u = (x - CENTER_X) / RADIUS
        val v = (y - CENTER_Y) / RADIUS
        val distance = sqrt(u * u + v * v)
        val coverage = ((1 - distance) * RADIUS / pixelSize + HALF).coerceIn(0.0, 1.0)
        if (coverage <= 0.0) return 0
        val color = surface(u, v)
        return ((coverage * FULL).toInt() shl ALPHA_SHIFT) or
            (channel(color.x) shl RED_SHIFT) or (channel(color.y) shl GREEN_SHIFT) or channel(color.z)
    }

    private fun surface(u: Double, v: Double): Rgb {
        val z = sqrt(max(0.0, 1 - u * u - v * v))
        val lambert = max(0.0, u * LIGHT_X + v * LIGHT_Y + z * LIGHT_Z)
        val mix = grain(u, v, z)
        val albedo = Rgb(
            Base.x * (1 - mix) + Dark.x * mix + tone,
            Base.y * (1 - mix) + Dark.y * mix + tone,
            Base.z * (1 - mix) + Dark.z * mix + tone,
        )
        // 홈 쪽(아래)은 빛이 덜 들어 어둡다
        val occlusion = 1 - OCCLUSION * smooth(OCCLUSION_FROM, 1.0, v)
        val shade = (AMBIENT + DIRECT * lambert) * occlusion
        val half = u * HALF_X + v * HALF_Y + z * HALF_Z
        val shine = max(0.0, half).pow(SHININESS) * SPECULAR
        return Rgb(
            albedo.x * shade + shine * FULL + BOUNCE.x * (1 - lambert),
            albedo.y * shade + shine * FULL + BOUNCE.y * (1 - lambert),
            albedo.z * shade + shine * FULL + BOUNCE.z * (1 - lambert),
        )
    }

    /** 선반에 걸어 깎은 공처럼 한 방향으로 흐르는 결과 가는 나이테. 0 이면 밝은 바탕, 1 이면 짙은 결. */
    private fun grain(u: Double, v: Double, z: Double): Double {
        val along = u * cos(axisAngle) + v * sin(axisAngle)
        val warp = sin(u * WARP_U + phases[0]) * WARP_AMOUNT +
            sin(v * WARP_V + phases[1]) * WARP_AMOUNT / 2 + z * WARP_Z
        val phase = (along + warp) * GRAIN_FREQUENCY
        val ring = HALF + HALF * sin(phase + phases[2])
        val harmonic = HALF + HALF * sin(phase * HARMONIC_RATIO + phases[1])
        val fine = HALF + HALF * sin((along + warp) * FINE_FREQUENCY + phases[FINE_PHASE])
        val line = (ring + HARMONIC_WEIGHT * harmonic) / (1 + HARMONIC_WEIGHT)
        return GRAIN_BASE + GRAIN_RANGE * line * line * line + FINE_RANGE * fine
    }

    private fun smooth(from: Double, to: Double, value: Double): Double {
        val t = ((value - from) / (to - from)).coerceIn(0.0, 1.0)
        return t * t * (SMOOTH_A - SMOOTH_B * t)
    }

    private fun channel(value: Double) = min(FULL.toDouble(), max(0.0, value)).toInt()

    private class Rgb(val x: Double, val y: Double, val z: Double)

    private companion object {
        val Base = Rgb(248.0, 235.0, 213.0)
        val Dark = Rgb(210.0, 176.0, 132.0)
        val BOUNCE = Rgb(10.0, 6.0, 2.0)
        const val RADIUS = 5.0
        const val CENTER_X = -0.15
        const val CENTER_Y = -0.45
        const val PHASE_COUNT = 4
        const val FINE_PHASE = 3
        const val SMOOTH_A = 3.0
        const val SMOOTH_B = 2.0
        const val HALF = 0.5
        const val FULL = 255
        const val FULL_TURN = 2 * PI
        const val ALPHA_SHIFT = 24
        const val RED_SHIFT = 16
        const val GREEN_SHIFT = 8
        const val TONE_RANGE = 3.0
        const val LIGHT_X = -0.50
        const val LIGHT_Y = -0.62
        const val LIGHT_Z = 0.60
        const val HALF_X = -0.26
        const val HALF_Y = -0.33
        const val HALF_Z = 0.91
        const val AMBIENT = 0.60
        const val DIRECT = 0.62
        const val OCCLUSION = 0.22
        const val OCCLUSION_FROM = 0.1
        const val SHININESS = 11.0
        const val SPECULAR = 0.30
        const val WARP_U = 2.3
        const val WARP_V = 4.1
        const val WARP_Z = 0.25
        const val WARP_AMOUNT = 0.14
        const val GRAIN_FREQUENCY = 24.0
        const val FINE_FREQUENCY = 31.0
        const val HARMONIC_RATIO = 2.7
        const val HARMONIC_WEIGHT = 0.35
        const val GRAIN_BASE = 0.03
        const val GRAIN_RANGE = 0.52
        const val FINE_RANGE = 0.07
    }
}
