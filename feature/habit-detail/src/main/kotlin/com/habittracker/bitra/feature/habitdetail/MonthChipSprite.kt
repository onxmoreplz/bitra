package com.habittracker.bitra.feature.habitdetail

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * 월 보기 날짜 칩 한 알을 미리 그린 그림 (2026-12-11, 실사화).
 * 도톰하게 솟은 원판(가운데는 평평하고 가장자리는 가파르게 둥글다)을 픽셀마다 법선으로 칠한다:
 * 왼쪽 위 빛의 면 음영, 매끈한 반사와 옅은 광택, 가장자리 안쪽 그늘, 아래 오른쪽에서 올라오는 반사광, 옆면 두께, 황동 핀과 핀 그림자.
 * 그림자까지 한 장에 담아 날짜마다 돌려 쓴다.
 */

/** [center] 는 그림 안에서 칩 중심의 위치(픽셀). */
internal class ChipSprite(val image: ImageBitmap, val center: Offset)

/** 칩 반지름(픽셀)과 재질마다 한 번만 그리고 돌려 쓰는 그림 보관함. */
internal class ChipSprites(wood: ImageBitmap) {
    private val grainWidth = wood.width
    private val grainHeight = wood.height
    private val grain: IntArray = wood.toPixelMap().let { map ->
        IntArray(grainWidth * grainHeight) { map.buffer[it] }
    }
    private val cache = HashMap<ChipKey, ChipSprite>()

    /** 날짜마다 나뭇결 조각의 다른 자리를 써서 결이 조금씩 다른 호두색 칩. */
    fun wood(radius: Int, variant: Int): ChipSprite {
        val slot = variant % WOOD_VARIANTS
        return cache.getOrPut(ChipKey(wood = true, radius = radius, variant = slot)) {
            val originX = (slot * GRAIN_STEP_X) % (grainWidth - GRAIN_WINDOW)
            val originY = (slot * GRAIN_STEP_Y) % (grainHeight - GRAIN_WINDOW)
            renderChip(radius, WoodMaterial) { u, v ->
                val x = (originX + (u * HALF + HALF) * GRAIN_WINDOW).toInt().coerceIn(0, grainWidth - 1)
                val y = (originY + (v * HALF + HALF) * GRAIN_WINDOW).toInt().coerceIn(0, grainHeight - 1)
                val argb = grain[y * grainWidth + x]
                ChipRgb(
                    r = (argb shr RED_SHIFT and CHANNEL_MASK).toDouble(),
                    g = (argb shr GREEN_SHIFT and CHANNEL_MASK).toDouble() * WOOD_GREEN,
                    b = (argb and CHANNEL_MASK).toDouble() * WOOD_BLUE,
                )
            }
        }
    }

    /** 상아색 칩: 아주 고운 낟알만 있는 매끈한 도자 같은 면. */
    fun ivory(radius: Int): ChipSprite =
        cache.getOrPut(ChipKey(wood = false, radius = radius, variant = 0)) {
            renderChip(radius, IvoryMaterial) { u, v ->
                val noise = sin(u * IVORY_NOISE_U + v * IVORY_NOISE_V) * IVORY_NOISE
                ChipRgb(IvoryBase.r + noise, IvoryBase.g + noise, IvoryBase.b + noise)
            }
        }
}

private data class ChipKey(val wood: Boolean, val radius: Int, val variant: Int)

private class ChipRgb(val r: Double, val g: Double, val b: Double)

/** 재질마다 다른 값: 반사의 날카로움과 세기, 옅은 광택, 아래서 올라오는 반사광, 옆면 색. */
private class ChipMaterial(
    val shininess: Double,
    val specular: Double,
    val sheen: Double,
    val bounce: ChipRgb,
    val side: ChipRgb,
)

private fun renderChip(radius: Int, material: ChipMaterial, albedo: (Double, Double) -> ChipRgb): ChipSprite {
    val margin = (radius * SHADOW_MARGIN).roundToInt()
    val size = 2 * (radius + margin)
    val center = size / 2f
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawShadow(canvas, center, radius, SOFT_SHADOW)
    drawShadow(canvas, center, radius, SHARP_SHADOW)
    val shader = ChipShader(material, albedo, radius)
    val pixels = IntArray(size * size) { index ->
        shader.pixel((index % size + HALF - center) / radius, (index / size + HALF - center) / radius)
    }
    canvas.drawBitmap(Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888), 0f, 0f, null)
    return ChipSprite(bitmap.asImageBitmap(), Offset(center, center))
}

/** 칩 아래 오른쪽으로 번지는 그림자: 넓게 흐린 층과 바닥에 붙은 또렷한 층. */
private fun drawShadow(canvas: Canvas, center: Float, radius: Int, layer: ShadowLayer) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = SHADOW_COLOR
        alpha = (layer.opacity * FULL_ALPHA).toInt()
        // BlurMaskFilter 반지름 = 가우스 시그마 / 0.57735
        maskFilter = BlurMaskFilter(layer.blur * radius / BLUR_SIGMA_PER_RADIUS, BlurMaskFilter.Blur.NORMAL)
    }
    canvas.drawCircle(center + layer.dx * radius, center + layer.dy * radius, radius.toFloat(), paint)
}

private class ShadowLayer(val dx: Float, val dy: Float, val blur: Float, val opacity: Float)

/** 칩 표면 한 점의 색. 좌표는 칩 반지름을 1 로 한 값이고 빛은 왼쪽 위에서 온다. */
private class ChipShader(
    private val material: ChipMaterial,
    private val albedo: (Double, Double) -> ChipRgb,
    private val radius: Int,
) {
    /** 위 면과 옆면을 겹친 한 점의 ARGB. 칩 밖이면 0 (투명). */
    fun pixel(u: Double, v: Double): Int {
        val topCover = cover(hypot(u, v))
        val sideCover = cover(hypot(u, v - SIDE_DROP))
        if (sideCover <= 0.0) return 0
        val alpha = topCover + sideCover * (1 - topCover)
        val top = if (topCover > 0.0) surface(u, v) else material.side
        val side = sideColor(u, v)
        val weightTop = topCover / alpha
        val color = ChipRgb(
            top.r * weightTop + side.r * (1 - weightTop),
            top.g * weightTop + side.g * (1 - weightTop),
            top.b * weightTop + side.b * (1 - weightTop),
        )
        return (channel(alpha * FULL) shl ALPHA_SHIFT) or (channel(color.r) shl RED_SHIFT) or
            (channel(color.g) shl GREEN_SHIFT) or channel(color.b)
    }

    private fun cover(distance: Double) = ((1 - distance) * radius + HALF).coerceIn(0.0, 1.0)

    /** 옆면은 아래로 갈수록 어둡다. */
    private fun sideColor(u: Double, v: Double): ChipRgb {
        val base = albedo(u, min(v, 0.0))
        val dark = SIDE_SHADE * (1 - SIDE_FALL * smooth(0.0, 1.0, v))
        return ChipRgb(
            material.side.r * dark + base.r * SIDE_TINT,
            material.side.g * dark + base.g * SIDE_TINT,
            material.side.b * dark + base.b * SIDE_TINT,
        )
    }

    private fun surface(u: Double, v: Double): ChipRgb {
        val d = hypot(u, v)
        // 가운데는 평평하고 가장자리로 갈수록 가파르게 둥근 솟은 원판
        val slope = smooth(FLAT_UNTIL, 1.0, d) * RIM_STEEPNESS
        val nz = 1 / sqrt(1 + slope * slope)
        val tilt = slope * nz / max(d, MIN_DISTANCE)
        val nx = u * tilt
        val ny = v * tilt
        val lambert = max(0.0, nx * LIGHT_X + ny * LIGHT_Y + nz * LIGHT_Z)
        val half = max(0.0, nx * HALF_X + ny * HALF_Y + nz * HALF_Z)
        val rim = smooth(OCCLUSION_FROM, 1.0, d)
        val facing = (OCCLUSION_BASE + OCCLUSION_BASE * (u * OCCLUSION_U + v * OCCLUSION_V)).coerceIn(0.0, 1.0)
        val occlusion = 1 - OCCLUSION * rim * facing
        val shade = (AMBIENT + DIRECT * lambert) * occlusion
        val shine = half.pow(material.shininess) * material.specular * (HALF + HALF * smooth(SHINE_FROM, SHINE_TO, d)) +
            material.sheen * lambert.pow(SHEEN_POWER)
        val lift = smooth(BOUNCE_FROM, 1.0, d) * (u * BOUNCE_U + v * BOUNCE_V).coerceIn(0.0, 1.0)
        val edge = 1 - EDGE_DARKEN * smooth(EDGE_FROM, 1.0, d)
        val base = albedo(u, v)
        val body = ChipRgb(
            (base.r * shade + shine * FULL * SHINE_R + material.bounce.r * lift) * edge,
            (base.g * shade + shine * FULL * SHINE_G + material.bounce.g * lift) * edge,
            (base.b * shade + shine * FULL * SHINE_B + material.bounce.b * lift) * edge,
        )
        return withPin(u, v, body)
    }

    /** 위쪽의 황동 핀: 작은 구, 칩 위에 드리우는 핀 그림자. */
    private fun withPin(u: Double, v: Double, body: ChipRgb): ChipRgb {
        val shadowDistance = hypot(u - PIN_SHADOW_X, v - PIN_Y - PIN_SHADOW_Y) / PIN_SHADOW_REACH
        val dim = 1 - PIN_SHADOW * (1 - smooth(0.0, 1.0, shadowDistance))
        val pu = u / PIN_RADIUS
        val pv = (v - PIN_Y) / PIN_RADIUS
        val pinDistance = hypot(pu, pv)
        val covered = ((1 - pinDistance) * PIN_RADIUS * radius + HALF).coerceIn(0.0, 1.0)
        if (covered <= 0.0) return ChipRgb(body.r * dim, body.g * dim, body.b * dim)
        val pz = sqrt(max(0.0, 1 - pinDistance * pinDistance))
        val lambert = max(0.0, pu * LIGHT_X + pv * LIGHT_Y + pz * LIGHT_Z)
        val glint = max(0.0, pu * HALF_X + pv * HALF_Y + pz * HALF_Z).pow(PIN_SHININESS) * PIN_GLINT * FULL
        val lit = PIN_AMBIENT + PIN_DIRECT * lambert
        return ChipRgb(
            body.r * dim * (1 - covered) + (Brass.r * lit + glint) * covered,
            body.g * dim * (1 - covered) + (Brass.g * lit + glint) * covered,
            body.b * dim * (1 - covered) + (Brass.b * lit + glint) * covered,
        )
    }

    private fun smooth(from: Double, to: Double, value: Double): Double {
        val t = ((value - from) / (to - from)).coerceIn(0.0, 1.0)
        return t * t * (SMOOTH_A - SMOOTH_B * t)
    }

    private fun channel(value: Double) = min(FULL, max(0.0, value)).toInt()

    private companion object {
        const val SMOOTH_A = 3.0
        const val SMOOTH_B = 2.0
    }
}

private const val HALF = 0.5
private const val FULL = 255.0
private const val FULL_ALPHA = 255f
private const val ALPHA_SHIFT = 24
private const val RED_SHIFT = 16
private const val GREEN_SHIFT = 8
private const val CHANNEL_MASK = 0xFF
private const val WOOD_VARIANTS = 6
private const val GRAIN_WINDOW = 128
private const val GRAIN_STEP_X = 53
private const val GRAIN_STEP_Y = 97
private const val WOOD_GREEN = 0.98
private const val WOOD_BLUE = 0.96
private const val IVORY_NOISE_U = 37.0
private const val IVORY_NOISE_V = 29.0
private const val IVORY_NOISE = 1.6
private const val SHADOW_MARGIN = 0.7f
private const val BLUR_SIGMA_PER_RADIUS = 0.57735f
private const val SIDE_DROP = 0.07
private const val SIDE_SHADE = 0.34
private const val SIDE_FALL = 0.35
private const val SIDE_TINT = 0.12
private const val MIN_DISTANCE = 1e-4
private const val FLAT_UNTIL = 0.5
private const val RIM_STEEPNESS = 1.9
private const val LIGHT_X = -0.45
private const val LIGHT_Y = -0.60
private const val LIGHT_Z = 0.66
private const val HALF_X = -0.247
private const val HALF_Y = -0.329
private const val HALF_Z = 0.911
private const val AMBIENT = 0.50
private const val DIRECT = 0.62
private const val OCCLUSION = 0.38
private const val OCCLUSION_FROM = 0.55
private const val OCCLUSION_BASE = 0.5
private const val OCCLUSION_U = 0.5
private const val OCCLUSION_V = 0.8
private const val SHINE_FROM = 0.3
private const val SHINE_TO = 0.9
private const val SHINE_R = 1.0
private const val SHINE_G = 0.97
private const val SHINE_B = 0.90
private const val SHEEN_POWER = 8.0
private const val BOUNCE_FROM = 0.7
private const val BOUNCE_U = 0.55
private const val BOUNCE_V = 0.8
private const val EDGE_FROM = 0.9
private const val EDGE_DARKEN = 0.18
private const val PIN_Y = -0.62
private const val PIN_RADIUS = 0.19
private const val PIN_SHADOW_X = 0.05
private const val PIN_SHADOW_Y = 0.12
private const val PIN_SHADOW_REACH = 0.30
private const val PIN_SHADOW = 0.45
private const val PIN_AMBIENT = 0.35
private const val PIN_DIRECT = 0.80
private const val PIN_SHININESS = 30.0
private const val PIN_GLINT = 0.90
private const val SHADOW_COLOR = 0xFF2A1C10.toInt()
private val SOFT_SHADOW = ShadowLayer(dx = 0.04f, dy = 0.16f, blur = 0.12f, opacity = 0.40f)
private val SHARP_SHADOW = ShadowLayer(dx = 0.01f, dy = 0.07f, blur = 0.035f, opacity = 0.45f)
private val IvoryBase = ChipRgb(r = 240.0, g = 233.0, b = 216.0)
private val Brass = ChipRgb(r = 196.0, g = 150.0, b = 76.0)
private val WoodMaterial = ChipMaterial(
    shininess = 48.0,
    specular = 0.38,
    sheen = 0.10,
    bounce = ChipRgb(r = 40.0, g = 22.0, b = 8.0),
    side = ChipRgb(r = 86.0, g = 56.0, b = 34.0),
)
private val IvoryMaterial = ChipMaterial(
    shininess = 36.0,
    specular = 0.30,
    sheen = 0.12,
    bounce = ChipRgb(r = 28.0, g = 15.0, b = 6.0),
    side = ChipRgb(r = 170.0, g = 160.0, b = 140.0),
)
