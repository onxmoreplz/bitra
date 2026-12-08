package com.habittracker.bitra.core.designsystem.component

import kotlin.math.roundToInt
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import java.util.concurrent.ConcurrentHashMap
import com.habittracker.bitra.core.physics.JarShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.tooling.preview.Preview
import com.habittracker.bitra.core.model.BeadStyle

// 시안(Jar.dc.html)의 병 윤곽을 60×78 좌표계로 그린다
private const val VIEW_W = JarArt.VIEW_W
private const val VIEW_H = JarArt.VIEW_H
private const val INSIDE_TOP = 12f
private const val INSIDE_BOTTOM = 71f

// 시안의 유리는 거의 투명하다: 뒤의 선반과 벽이 비쳐 보이게 옅게 칠한다
private val GlassFill = Color(0x38FFFFFF)
// 시안: 진한 잉크색을 옅게 (#2b2926, 42%)
private val GlassLine = Color(0x8C6F7A82)
/** 목록·선반·빈 병 애니메이션이 함께 쓰는 병 그림의 좌표계와 구슬 색. */
object JarArt {
    const val VIEW_W = 60f
    const val VIEW_H = 78f
    val WhiteBead = Color(0xFFF1EEE9)
    val WhiteBeadShade = Color(0xFFD3CCC4)
    val WoodBead = Color(0xFFEBD3B6)
    val WoodBeadShade = Color(0xFFCDA983)
}

private val LidWood = Color(0xFFCFA474)
private val LidTopLeft = Offset(18.5f, 4.2f)
private val LidSize = Size(23f, 4.6f)
private const val LID_CORNER = 1.6f

private val Shadow = Color(0x2E2B2926)
private val ShadowSoft = Color(0x142B2926)
private val EdgeShade = Brush.horizontalGradient(
    0f to Color(0x2E2B2926),
    EDGE_FADE to Color(0x00000000),
    1f - EDGE_FADE to Color(0x00000000),
    1f to Color(0x2E2B2926),
    startX = JAR_CENTER - JAR_HALF_WIDTH - EDGE_PAD,
    endX = JAR_CENTER + JAR_HALF_WIDTH + EDGE_PAD,
)
private val GlassHalo = Color(0x1A2B2926)
private val GlassBase = Color(0x242B2926)
private val BaseTopLeft = Offset(12f, 64f)
private val BaseSize = Size(36f, 9f)
private val WoodBeadDeep = Color(0xFFC27A58)
private val WhiteBeadDeep = Color(0xFFB9AEA9)
private val BeadContact = Color(0x2E2B2926)

/**
 * 목록 화면의 작은 유리병. 3D 장면 대신 2D로 그려 목록이 가볍다.
 * 병 안에 쌓인 구슬 양으로 지금 병의 진행도(0~100)를 보여준다.
 */
@Composable
fun JarThumbnail(
    beadsInJar: Int,
    capacity: Int,
    beadStyle: BeadStyle,
    modifier: Modifier = Modifier,
    /** 다 채워 뚜껑을 닫은 병 (선반의 완성 병). */
    sealed: Boolean = false,
    /** 함께 채우는 병: 원목색 구슬의 비율. 주면 [beadStyle] 대신 이 비율로 두 색을 고르게 섞는다. */
    woodShare: Float? = null,
) {
    Canvas(modifier = modifier.aspectRatio(VIEW_W / VIEW_H)) {
        val scale = size.width / VIEW_W
        withTransform({ scale(scale, scale, pivot = Offset.Zero) }) {
            val fraction = beadsInJar.coerceIn(0, capacity) / capacity.toFloat()
            drawJar(fraction, beadStyle, woodShare = woodShare)
            if (sealed) drawRoundRect(LidWood, LidTopLeft, LidSize, CornerRadius(LID_CORNER))
        }
    }
}

// 윤곽: 물방울형 화병 (JarShape.teardrop 과 같은 비율). 좁은 입구에서 시작해 아래 30% 높이가 가장 넓고 둥글게 바닥으로 모인다.
private val OutlineStart = Offset(20f, 8f)
private class Curve(val c1: Offset, val c2: Offset, val end: Offset)

private val OutlineCurves = listOf(
    Curve(Offset(17f, 24f), Offset(10f, 36f), Offset(10f, 52f)),
    Curve(Offset(10f, 63f), Offset(13f, 71f), Offset(18.6f, 71f)),
)
private val OutlineBottomRight = Offset(41.4f, 71f)
private val OutlineCurvesUp = listOf(
    Curve(Offset(47f, 71f), Offset(50f, 63f), Offset(50f, 52f)),
    Curve(Offset(50f, 36f), Offset(43f, 24f), Offset(40f, 8f)),
)
private val ShadowTopLeft = Offset(14f, 69.4f)
private val ShadowSize = Size(32f, 5.2f)
private val SoftTopLeft = ShadowTopLeft - Offset(SHADOW_SPREAD, 0f)
private val SoftSize = Size(ShadowSize.width + SHADOW_SPREAD * 2, ShadowSize.height + 1f)
private val RimTopLeft = Offset(20f, 6.2f)
private val RimSize = Size(20f, 3.6f)
private const val OUTLINE_WIDTH = 0.9f
private const val HALO_WIDTH = 2.2f
private const val BASE_WIDTH = 0.8f
private const val SHADOW_SPREAD = 3f
private const val EDGE_FADE = 0.2f
private const val EDGE_PAD = 10f
private const val TONE_REACH = 0.4f
private const val TONE_PRIME = 37
private const val TONE_STEPS = 11
private const val CONTACT_SCALE = 1.04f
private const val CONTACT_SHIFT_X = 0.12f
private const val CONTACT_SHIFT_Y = 0.22f
private const val RIM_WIDTH = 0.8f

private fun Path.curveTo(curve: Curve) =
    cubicTo(curve.c1.x, curve.c1.y, curve.c2.x, curve.c2.y, curve.end.x, curve.end.y)

private fun jarOutline() = Path().apply {
    moveTo(OutlineStart.x, OutlineStart.y)
    OutlineCurves.forEach { curveTo(it) }
    lineTo(OutlineBottomRight.x, OutlineBottomRight.y)
    OutlineCurvesUp.forEach { curveTo(it) }
    close()
}

internal fun DrawScope.drawJar(
    fraction: Float,
    beadStyle: BeadStyle,
    beadRadius: Float = THUMB_BEAD_RADIUS,
    woodShare: Float? = null,
) = drawJarGlass(inside = { drawBeads(fraction, beadStyle, beadRadius, woodShare) })

/**
 * 60×78 좌표계의 유리병. [inside] 는 병 안쪽으로 잘라 그리고, [above] 는 자르지 않고 유리 앞에 그린다
 * (입구 위에서 떨어지는 구슬처럼 병 밖으로 나가는 것).
 */
internal fun DrawScope.drawJarGlass(inside: DrawScope.() -> Unit, above: DrawScope.() -> Unit = {}) {
    val outline = jarOutline()
    drawOval(Shadow, topLeft = ShadowTopLeft, size = ShadowSize)
    drawOval(ShadowSoft, topLeft = SoftTopLeft, size = SoftSize)
    drawPath(outline, GlassFill)
    clipPath(outline) {
        // 유리가 두꺼운 가장자리는 옅게 어둡고 가운데는 맑다 (흰 줄 반사 대신)
        drawRect(EdgeShade, topLeft = Offset(0f, 0f), size = Size(VIEW_W, VIEW_H))
        inside()
        // 바닥은 유리가 두꺼워 한 겹 더 보인다
        drawOval(GlassBase, topLeft = BaseTopLeft, size = BaseSize, style = Stroke(width = BASE_WIDTH))
    }
    above()
    drawPath(outline, GlassHalo, style = Stroke(width = HALO_WIDTH))
    drawPath(outline, GlassLine, style = Stroke(width = OUTLINE_WIDTH))
    drawOval(GlassLine, topLeft = RimTopLeft, size = RimSize, style = Stroke(width = RIM_WIDTH))
}

/**
 * 바닥부터 구슬을 한 알씩 엇갈려 쌓는다 (시안). 가득 찬 병의 자리를 [beadSlots] 로 미리 구해 두고,
 * 진행도만큼 아래 자리부터 채운다. 두 색 섞기(ALTERNATING)는 자리마다 정해진 섞임이라 다시 그려도 같다.
 * [woodShare] 가 있으면(함께 채우는 병) 자리마다 비율을 누적해 원목색을 고르게 흩는다.
 * 실제 병의 담긴 순서와는 다르다 — 작은 그림의 자리 수(35)가 구슬 수와 맞지 않아 비율만 옮긴다.
 */
private fun DrawScope.drawBeads(fraction: Float, beadStyle: BeadStyle, radius: Float, woodShare: Float?) {
    val slots = beadSlots(radius)
    val count = (slots.size * fraction).roundToInt()
    for (i in 0 until count) {
        val wood = if (woodShare != null) {
            isWoodSlot(i, woodShare)
        } else {
            when (beadStyle) {
                BeadStyle.WHITE -> false
                BeadStyle.WOOD -> true
                BeadStyle.ALTERNATING -> (i * MIX_PRIME + i / MIX_ROW) % 2 == 0
            }
        }
        drawJarBead(slots[i], wood, radius = radius, tone = ((i * TONE_PRIME) % TONE_STEPS) / TONE_STEPS.toFloat())
    }
}

/** [index] 번째 자리가 원목색인가: 앞 자리까지의 원목색 수가 비율을 따라가도록 한 알씩 정한다. */
internal fun isWoodSlot(index: Int, woodShare: Float): Boolean {
    val share = woodShare.coerceIn(0f, 1f)
    return floor((index + 1) * share + SHARE_EPSILON) > floor(index * share + SHARE_EPSILON)
}

/** 무광 구슬 한 알: 왼쪽 위가 밝은 방사형 그라데이션. 로딩 병과 같이 쓴다. */
internal fun DrawScope.drawJarBead(
    center: Offset,
    wood: Boolean,
    alpha: Float = 1f,
    radius: Float = THUMB_BEAD_RADIUS,
    /** 0~1: 구슬마다 색이 조금씩 달라 보이게 한다. 0 이면 기본색. */
    tone: Float = 0f,
) {
    if (alpha <= 0f) return
    val deep = if (wood) WoodBeadDeep else WhiteBeadDeep
    val light = lerp(if (wood) JarArt.WoodBead else JarArt.WhiteBead, deep, tone * TONE_REACH)
    val shade = lerp(if (wood) JarArt.WoodBeadShade else JarArt.WhiteBeadShade, deep, tone * TONE_REACH)
    val highlight = if (wood) WoodHighlight else WhiteHighlight
    // 구슬 아래에 맞닿은 곳의 어두운 그림자 (구슬이 떠 보이지 않게)
    drawCircle(
        color = BeadContact,
        radius = radius * CONTACT_SCALE,
        center = center + Offset(radius * CONTACT_SHIFT_X, radius * CONTACT_SHIFT_Y),
        alpha = alpha,
    )
    drawCircle(
        brush = Brush.radialGradient(
            0f to highlight,
            HIGHLIGHT_STOP to light,
            1f to shade,
            center = center + Offset(-radius * HIGHLIGHT_SHIFT, -radius * HIGHLIGHT_SHIFT),
            radius = radius * GRADIENT_REACH,
        ),
        radius = radius,
        center = center,
        alpha = alpha,
    )
}

/**
 * 가득 찬 병의 구슬 자리: 바닥 줄부터, 줄마다 반 알씩 엇갈리고, 병 벽 안쪽에 들어오는 자리만.
 * 구슬 반지름마다 한 번만 계산해 둔다 (목록은 3.6 → 35자리, 위젯은 더 작은 구슬로 100자리 안팎).
 */
private fun beadSlots(radius: Float): List<Offset> = SlotCache.getOrPut(radius) {
    buildList {
        val shape = JarShape.teardrop(height = INSIDE_BOTTOM - INSIDE_TOP, maxRadius = JAR_HALF_WIDTH)
        val span = ceil(JAR_HALF_WIDTH / (radius * 2)) * radius * 2
        var row = 0
        var y = INSIDE_BOTTOM - radius
        while (y >= INSIDE_TOP + radius) {
            val half = shape.innerRadiusAt(INSIDE_BOTTOM - y) - radius * WALL_GAP
            var x = JAR_CENTER - span + if (row % 2 == 0) 0f else radius
            while (x <= JAR_CENTER + span) {
                if (abs(x - JAR_CENTER) <= half) add(Offset(x, y))
                x += radius * 2
            }
            y -= radius * ROW_STEP
            row++
        }
    }
}

private val SlotCache = ConcurrentHashMap<Float, List<Offset>>()

private val WoodHighlight = Color(0xFFFAF1E8)
private val WhiteHighlight = Color(0xFFFFFFFF)
internal const val THUMB_BEAD_RADIUS = 3.6f
private const val HIGHLIGHT_STOP = 0.45f
private const val HIGHLIGHT_SHIFT = 0.38f
private const val GRADIENT_REACH = 1.6f
private const val JAR_CENTER = 30f
private const val JAR_HALF_WIDTH = 20f
private const val WALL_GAP = 0.7f
private const val ROW_STEP = 1.74f
private const val MIX_PRIME = 7
private const val MIX_ROW = 3
// 0.5 × 2 = 0.99999 같은 오차로 자리가 하나 밀리지 않게
private const val SHARE_EPSILON = 1e-4f

@Preview(widthDp = 112)
@Composable
internal fun JarThumbnailPreview() {
    JarThumbnail(beadsInJar = 34, capacity = 100, beadStyle = BeadStyle.ALTERNATING)
}
