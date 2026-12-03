package com.habittracker.bitra.feature.habitdetail

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * 판에 꽂힌 너도밤나무 막대 한 개를 미리 그린 그림. 그림자까지 포함하고, [anchor]가 구멍 중심이다.
 *
 * 막대는 판을 위에서 내려다본 원통으로 보고 광선을 쏴서 그린다 (옆면 음영·끝단 타원·나뭇결·나이테).
 * 날마다 그리면 무거우므로 판 크기마다 몇 장만 만들어 날짜마다 돌려 쓴다.
 * 단위는 판 단위([YearBoardGrid])이고, [create]의 pixelsPerUnit 으로 화면 픽셀에 맞춘다.
 */
internal class PegSprite(val image: ImageBitmap, val anchor: Offset) {

    companion object {
        /** 막대 나뭇결·색이 조금씩 다른 [VARIANTS]장. 날짜마다 번갈아 쓴다. */
        fun createSet(pixelsPerUnit: Float): List<PegSprite> =
            List(VARIANTS) { create(pixelsPerUnit, seed = it) }

        fun create(pixelsPerUnit: Float, seed: Int): PegSprite {
            val width = ceil((SPRITE_MAX_X - SPRITE_MIN_X) * pixelsPerUnit).toInt()
            val height = ceil((SPRITE_MAX_Y - SPRITE_MIN_Y) * pixelsPerUnit).toInt()
            val anchor = Offset(-SPRITE_MIN_X * pixelsPerUnit, -SPRITE_MIN_Y * pixelsPerUnit)
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawShadow(canvas, anchor, pixelsPerUnit, SHADOW_SOFT_BLUR, SHADOW_SOFT_ALPHA)
            drawShadow(canvas, anchor, pixelsPerUnit, SHADOW_SHARP_BLUR, SHADOW_SHARP_ALPHA)
            val wood = PegWood(Random(seed + SEED_BASE))
            val pixels = IntArray(width * height) { index ->
                wood.pixel(
                    x = ((index % width - anchor.x) / pixelsPerUnit).toDouble(),
                    y = ((index / width - anchor.y) / pixelsPerUnit).toDouble(),
                    pixel = 1.0 / pixelsPerUnit,
                )
            }
            canvas.drawBitmap(Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888), 0f, 0f, null)
            return PegSprite(bitmap.asImageBitmap(), anchor)
        }

        /** 구멍에서 막대 끝이 판에 비친 자리까지 이어진 그림자. 흐리게 번진 층과 또렷한 층을 겹친다. */
        private fun drawShadow(canvas: Canvas, anchor: Offset, ppu: Float, blur: Float, opacity: Float) {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = SHADOW_COLOR
                alpha = (opacity * FULL_ALPHA).toInt()
                strokeWidth = PegGeometry.RADIUS * 2 * ppu
                strokeCap = Paint.Cap.ROUND
                // BlurMaskFilter 반지름 → 가우스 시그마 변환 (시그마 = 0.57735 × 반지름 + 0.5)
                maskFilter = BlurMaskFilter(blur * ppu / BLUR_SIGMA_PER_RADIUS, BlurMaskFilter.Blur.NORMAL)
            }
            val end = PegGeometry.shadowEnd
            canvas.drawLine(anchor.x, anchor.y, anchor.x + end.x * ppu, anchor.y + end.y * ppu, paint)
        }

        const val VARIANTS = 4
        private const val SEED_BASE = 7
        private const val SPRITE_MIN_X = -15f
        private const val SPRITE_MAX_X = 19f
        private const val SPRITE_MIN_Y = -13f
        private const val SPRITE_MAX_Y = 24f
        private const val SHADOW_COLOR = 0xFF46301A.toInt()
        private const val SHADOW_SOFT_BLUR = 3.0f
        private const val SHADOW_SOFT_ALPHA = 0.26f
        private const val SHADOW_SHARP_BLUR = 0.9f
        private const val SHADOW_SHARP_ALPHA = 0.38f
        private const val BLUR_SIGMA_PER_RADIUS = 0.57735f
        private const val FULL_ALPHA = 255f
    }
}

/** 막대 모양과 빛. 막대는 왼쪽 아래로 기울어 판에서 솟고, 빛은 왼쪽 위·앞에서 온다. */
internal object PegGeometry {
    const val RADIUS = 3.3f
    private const val LENGTH = 11f
    private const val HEIGHT = 12f
    private const val ANGLE_DEGREES = 212.0
    private const val LIGHT_X = -0.75
    private const val LIGHT_Y = -0.25
    private const val LIGHT_Z = 0.62

    private val radians = Math.toRadians(ANGLE_DEGREES)

    /** 막대 축 (구멍 → 끝). 화면 y는 아래가 +, z는 판에서 위로 +. */
    val axis = Vec(cos(radians) * LENGTH, -sin(radians) * LENGTH, HEIGHT.toDouble())
    val axisLength = axis.length
    val unit = axis / axisLength
    val light = Vec(LIGHT_X, LIGHT_Y, LIGHT_Z).let { it / it.length }

    /** 끝단 면의 두 방향 (나이테 좌표). */
    val capU = unit.cross(Vec(0.0, 0.0, 1.0)).let { it / it.length }
    val capV = unit.cross(capU)

    /** 막대 끝이 판에 드리우는 자리 (구멍 기준). */
    val shadowEnd = Offset(
        (axis.x - light.x / light.z * axis.z).toFloat(),
        (axis.y - light.y / light.z * axis.z).toFloat(),
    )
}

internal data class Vec(val x: Double, val y: Double, val z: Double) {
    val length: Double get() = sqrt(x * x + y * y + z * z)
    operator fun div(d: Double) = Vec(x / d, y / d, z / d)
    operator fun plus(o: Vec) = Vec(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: Vec) = Vec(x - o.x, y - o.y, z - o.z)
    operator fun times(d: Double) = Vec(x * d, y * d, z * d)
    infix fun dot(o: Vec) = x * o.x + y * o.y + z * o.z
    fun cross(o: Vec) = Vec(y * o.z - z * o.y, z * o.x - x * o.z, x * o.y - y * o.x)
}

/** 막대 표면 한 점의 색. 너도밤나무: 밝은 바탕에 옆면은 길이 방향 결, 끝단은 나이테. */
private class PegWood(random: Random) {
    private val tone = (random.nextDouble() * 2 - 1) * TONE_RANGE
    private val phases = DoubleArray(GRAIN_FREQUENCIES.size) { random.nextDouble() * FULL_TURN }

    // 원목 중심(심)은 막대 밖에 있는 경우가 많아 끝단 나이테가 곡선 줄무늬로 보인다
    private val pithU = random.gaussian() * PITH_SPREAD * PegGeometry.RADIUS
    private val pithV = random.gaussian() * PITH_SPREAD * PegGeometry.RADIUS
    private val fleckSeed = random.nextInt()

    /** (x, y) 판 단위 지점의 색. 막대에 닿지 않으면 투명. 한 픽셀을 [SAMPLES]×[SAMPLES]로 나눠 평균낸다. */
    fun pixel(x: Double, y: Double, pixel: Double): Int {
        var r = 0.0
        var g = 0.0
        var b = 0.0
        var hits = 0
        for (i in 0 until SAMPLES) {
            for (j in 0 until SAMPLES) {
                val sx = x + pixel * (i + HALF) / SAMPLES
                val sy = y + pixel * (j + HALF) / SAMPLES
                val color = sample(sx, sy) ?: continue
                r += color.x
                g += color.y
                b += color.z
                hits++
            }
        }
        if (hits == 0) return 0
        val alpha = (FULL * hits / (SAMPLES * SAMPLES)).toInt()
        return (alpha shl ALPHA_SHIFT) or (channel(r / hits) shl RED_SHIFT) or
            (channel(g / hits) shl GREEN_SHIFT) or channel(b / hits)
    }

    private fun sample(x: Double, y: Double): Vec? {
        val hit = PegRay.cast(x, y) ?: return null
        val lambert = (hit.normal dot PegGeometry.light).coerceIn(0.0, 1.0)
        val mix = if (hit.onCap) capRings(hit.point) else sideGrain(hit.normal, hit.along)
        var albedo = Base * (1 - mix) + Dark * mix + Vec(tone, tone, tone)
        if (isFleck(x, y)) albedo = albedo * FLECK_DARKEN
        var shade = SHADE_AMBIENT + SHADE_DIRECT * lambert
        if (!hit.onCap) {
            // 옆 가장자리를 살짝 어둡게 해 판과 섞이지 않게 하고, 밑동 쪽은 아주 조금만 어둡게
            shade *= RIM_BASE + RIM_RANGE * sqrt(abs(hit.normal.z))
            shade *= ROOT_BASE + ROOT_RANGE * (hit.along / PegGeometry.axisLength)
        }
        // 그늘진 면은 판에서 반사된 빛으로 따뜻하게
        return albedo * shade + WarmBounce * (1 - lambert)
    }

    private fun sideGrain(normal: Vec, along: Double): Double {
        val angle = atan2(normal dot PegGeometry.capV, normal dot PegGeometry.capU)
        var sum = 0.0
        GRAIN_FREQUENCIES.forEachIndexed { index, frequency ->
            val phase = phases[index]
            val wave = GRAIN_WAVE * frequency * sin(along * GRAIN_ALONG + phase)
            sum += sin(frequency * angle + phase + wave) / (index + 1)
        }
        return (HALF + GRAIN_CONTRAST * sum).coerceIn(0.0, 1.0) * SIDE_MIX
    }

    private fun capRings(point: Vec): Double {
        val onCap = point - PegGeometry.axis
        val u = (onCap dot PegGeometry.capU) - pithU
        val v = (onCap dot PegGeometry.capV) - pithV
        val distance = sqrt(u * u + v * v)
        val wobble = RING_WOBBLE * sin(atan2(v, u) * RING_LOBES)
        val ring = HALF + HALF * sin(distance * FULL_TURN / RING_PERIOD + wobble)
        return CAP_MIX_BASE + CAP_MIX_RANGE * ring * ring * ring
    }

    /** 너도밤나무의 작은 물관 점. 좌표로 정하므로 다시 그려도 같은 자리에 찍힌다. */
    private fun isFleck(x: Double, y: Double): Boolean {
        var hash = (x * FLECK_GRID).toInt() * FLECK_PRIME_X xor (y * FLECK_GRID).toInt() * FLECK_PRIME_Y
        hash = hash xor fleckSeed
        hash = hash xor (hash ushr HASH_SHIFT)
        hash *= FLECK_PRIME_X
        return (hash ushr HASH_SHIFT and HASH_MASK) < FLECK_CHANCE * HASH_MASK
    }

    private fun channel(value: Double) = value.toInt().coerceIn(0, FULL)

    /** 표준정규분포 값 (Box–Muller). kotlin.random 에는 가우스 분포가 없다. */
    private fun Random.gaussian(): Double {
        val u1 = nextDouble().coerceAtLeast(Double.MIN_VALUE)
        return sqrt(2 * -ln(u1)) * cos(FULL_TURN * nextDouble())
    }

    private companion object {
        val Base = Vec(238.0, 208.0, 166.0)
        val Dark = Vec(204.0, 160.0, 110.0)
        val WarmBounce = Vec(6.0, 2.0, -6.0)
        val GRAIN_FREQUENCIES = doubleArrayOf(5.0, 9.0, 14.0, 23.0, 37.0, 61.0)
        const val SAMPLES = 2
        const val HALF = 0.5
        const val FULL = 255
        const val ALPHA_SHIFT = 24
        const val RED_SHIFT = 16
        const val GREEN_SHIFT = 8
        const val FULL_TURN = 2 * PI
        const val TONE_RANGE = 6.0
        const val PITH_SPREAD = 1.6
        const val GRAIN_WAVE = 0.08
        const val GRAIN_ALONG = 0.35
        const val GRAIN_CONTRAST = 0.28
        const val SIDE_MIX = 0.6
        const val RING_PERIOD = 0.55
        const val RING_WOBBLE = 0.6
        const val RING_LOBES = 3
        const val CAP_MIX_BASE = 0.15
        const val CAP_MIX_RANGE = 0.6
        const val SHADE_AMBIENT = 0.80
        const val SHADE_DIRECT = 0.30
        const val RIM_BASE = 0.80
        const val RIM_RANGE = 0.20
        const val ROOT_BASE = 0.94
        const val ROOT_RANGE = 0.06
        const val FLECK_DARKEN = 0.93
        const val FLECK_CHANCE = 0.025
        const val HASH_SHIFT = 16
        const val HASH_MASK = 0xFFFF
        const val FLECK_GRID = 8.0
        const val FLECK_PRIME_X = 73_856_093
        const val FLECK_PRIME_Y = 19_349_663
    }
}

/** 위에서 수직으로 내려오는 광선이 막대(옆면 원통 + 끝단 원판)에 닿는 가장 높은 점. */
private object PegRay {
    class Hit(val point: Vec, val normal: Vec, val along: Double, val onCap: Boolean)

    fun cast(x: Double, y: Double): Hit? {
        val u = PegGeometry.unit
        val r = PegGeometry.RADIUS.toDouble()
        val length = PegGeometry.axisLength
        val k = x * u.x + y * u.y
        val side = sideHeight(x, y, k, r, length)
        val capZ = (length - k) / u.z
        val capHit = capZ >= 0 && x * x + y * y + capZ * capZ - length * length <= r * r
        return when {
            capHit && (side == null || capZ >= side) -> Hit(Vec(x, y, capZ), u, length, onCap = true)
            side != null -> {
                val point = Vec(x, y, side)
                val along = point dot u
                Hit(point, (point - u * along) / r, along, onCap = false)
            }
            else -> null
        }
    }

    /** 무한 원통과 만나는 높은 쪽 z. 막대 길이 안이고 판 위일 때만. */
    private fun sideHeight(x: Double, y: Double, k: Double, r: Double, length: Double): Double? {
        val uz = PegGeometry.unit.z
        val a = 1 - uz * uz
        val b = -(2 * k * uz)
        val c = x * x + y * y - k * k - r * r
        val disc = b * b - QUADRATIC_FOUR * a * c
        if (disc < 0) return null
        val z = (-b + sqrt(disc)) / (2 * a)
        val along = k + z * uz
        return z.takeIf { it >= 0 && along in 0.0..length }
    }

    private const val QUADRATIC_FOUR = 4
}
