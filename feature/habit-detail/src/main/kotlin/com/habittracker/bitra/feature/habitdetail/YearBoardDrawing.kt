package com.habittracker.bitra.feature.habitdetail

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.format.TextStyle as DateTextStyle
import java.util.Locale

/*
 * 한 해 보기 판 그리기 (2026-12-11 시안 "연 보기"로 개편).
 * 밝은 물푸레 판 → 새긴 글자 → 5줄마다 가는 줄 → 칸마다 오목한 홈 → 담은 날의 막대. 단위는 판 단위([YearBoardGrid]).
 */

/** 판 바탕: 밝은 물푸레 그림을 둥근 모서리로 오려 깔고, 가장자리에 밝은 테를 두른다. */
internal fun DrawScope.drawBoardBase(wood: ImageBitmap, unit: Float) {
    val corner = CornerRadius(BOARD_CORNER * unit)
    val shape = Path().apply { addRoundRect(RoundRect(0f, 0f, size.width, size.height, corner)) }
    clipPath(shape) {
        drawImage(wood, dstSize = IntSize(size.width.toInt(), size.height.toInt()))
    }
    drawBevel(corner, unit)
}

/**
 * 가장자리 모따기(chamfer): 왼쪽 위는 빛을 받아 밝고 오른쪽 아래는 그늘져 어둡다.
 * 가운데 구간은 투명해서 판 면은 그대로 보이고, 맨 바깥에 아주 가는 어두운 선으로 두께의 끝을 또렷이 한다.
 */
private fun DrawScope.drawBevel(corner: CornerRadius, unit: Float) {
    val width = BEVEL_WIDTH * unit
    val inset = width / 2
    val bevel = Brush.linearGradient(
        BEVEL_LIGHT_STOP to BevelLight,
        BEVEL_CLEAR_FROM to BevelClear,
        BEVEL_CLEAR_TO to BevelClear,
        1f to BevelDark,
        start = Offset.Zero,
        end = Offset(size.width, size.height),
    )
    drawRoundRect(
        bevel,
        topLeft = Offset(inset, inset),
        size = Size(size.width - width, size.height - width),
        cornerRadius = corner,
        style = Stroke(width = width),
    )
    val hair = HAIRLINE_WIDTH * unit
    drawRoundRect(
        BoardHairline,
        topLeft = Offset(hair / 2, hair / 2),
        size = Size(size.width - hair, size.height - hair),
        cornerRadius = corner,
        style = Stroke(width = hair),
    )
}

/** 판에 새긴 글자: 아래쪽에 밝은 턱을 먼저 그리고 그 위에 어두운 글자를 얹는다. */
internal fun DrawScope.drawLabels(textMeasurer: TextMeasurer, unit: Float) {
    val locale = Locale.getDefault()
    val monthStyle = TextStyle(color = Engraving, fontSize = MONTH_LABEL_SP.sp, fontWeight = FontWeight.SemiBold)
    val dayStyle = monthStyle.copy(fontSize = DAY_LABEL_SP.sp)
    // 기기 언어의 짧은 월 이름: 영어 Jan…Dec, 한국어 1월…12월
    Month.entries.forEachIndexed { index, month ->
        val x = YearBoardGrid.center(index + 1, 1).x * unit
        val label = month.getDisplayName(DateTextStyle.SHORT, locale)
        engrave(textMeasurer, label, monthStyle, Offset(x, YearBoardGrid.MONTH_LABEL_Y * unit), unit)
    }
    for (day in 1..YearBoardGrid.DAYS) {
        val y = YearBoardGrid.center(1, day).y * unit
        engrave(textMeasurer, day.toString(), dayStyle, Offset(YearBoardGrid.DAY_LABEL_X * unit, y), unit)
    }
}

/** 판 아래쪽에 새긴 "bitra". */
internal fun DrawScope.drawBrand(textMeasurer: TextMeasurer, unit: Float) {
    val style = TextStyle(
        color = Engraving.copy(alpha = BRAND_ALPHA),
        fontSize = BRAND_SP.sp,
        fontFamily = FontFamily.Serif,
        fontStyle = FontStyle.Italic,
        letterSpacing = BRAND_SPACING.sp,
    )
    val y = (YearBoardGrid.TOP + YearBoardGrid.ROW * YearBoardGrid.DAYS + YearBoardGrid.BRAND_OFFSET) * unit
    engrave(textMeasurer, BRAND, style, Offset(size.width / 2, y), unit)
}

/** [center] 를 글자 가운데로 새긴다. */
private fun DrawScope.engrave(
    textMeasurer: TextMeasurer,
    text: String,
    style: TextStyle,
    center: Offset,
    unit: Float,
) {
    val light = textMeasurer.measure(text, style.copy(color = EngravingLight))
    val topLeft = Offset(center.x - light.size.width / 2f, center.y - light.size.height / 2f)
    drawText(light, topLeft = topLeft + Offset(ENGRAVE_SHIFT_X, ENGRAVE_SHIFT_Y) * unit)
    drawText(textMeasurer.measure(text, style), topLeft = topLeft)
}

/** 날짜를 5줄씩 묶는 가는 줄: 어두운 홈 아래에 밝은 턱을 겹쳐 새긴 듯 보이게 한다. */
internal fun DrawScope.drawGroupLines(unit: Float) {
    val left = YearBoardGrid.LINE_LEFT * unit
    val right = (YearBoardGrid.WIDTH - YearBoardGrid.LINE_RIGHT) * unit
    for (group in 1 until YearBoardGrid.DAYS / GROUP) {
        val y = (YearBoardGrid.TOP + YearBoardGrid.ROW * group * GROUP) * unit
        val stroke = LINE_WIDTH * unit
        val groove = fadedLine(GroupLine, left, right)
        val ledge = fadedLine(EngravingLight, left, right)
        drawLine(groove, Offset(left, y), Offset(right, y), strokeWidth = stroke)
        drawLine(ledge, Offset(left, y + stroke), Offset(right, y + stroke), strokeWidth = stroke)
    }
}

/** 양 끝에서 서서히 사라지는 가로 줄 붓. */
private fun fadedLine(color: Color, left: Float, right: Float) = Brush.horizontalGradient(
    0f to color.copy(alpha = 0f),
    LINE_FADE to color,
    1f - LINE_FADE to color,
    1f to color.copy(alpha = 0f),
    startX = left,
    endX = right,
)

internal fun DrawScope.drawDays(
    year: Int,
    beadDays: BeadDays,
    today: LocalDate,
    pegs: List<PegSprite>,
    unit: Float,
) {
    // 막대 그림자가 아래 칸으로 드리우므로 위 → 아래, 왼쪽 → 오른쪽 순서로 그린다
    for (day in 1..YearBoardGrid.DAYS) {
        for (month in 1..YearBoardGrid.MONTHS) {
            if (day > YearMonth.of(year, month).lengthOfMonth()) continue
            val date = LocalDate.of(year, month, day)
            val center = YearBoardGrid.center(month, day) * unit
            if (date.isAfter(today)) {
                // 앞으로 올 날은 홈 없이 작은 점만 찍는다 (시안)
                drawCircle(FutureDot, radius = FUTURE_DOT * unit, center = center)
            } else {
                val peg = pegs[(month * YearBoardGrid.DAYS + day) % pegs.size].takeIf { date in beadDays }
                drawPastDay(center, peg, isToday = date == today, unit = unit)
            }
        }
    }
}

/** 지나간 날 하나: 홈 → (담았으면) 막대 → (오늘이면) 둘레의 짙은 테. */
private fun DrawScope.drawPastDay(center: Offset, peg: PegSprite?, isToday: Boolean, unit: Float) {
    drawHole(center, unit)
    if (peg != null) drawImage(peg.image, topLeft = center - peg.anchor)
    if (isToday) drawTodayRing(center, unit)
}

/**
 * 칸의 오목한 홈 (시안): 바깥 아래·오른쪽에 밝은 턱, 안쪽 왼쪽 위에 그늘 초승달, 바닥은 판보다 살짝 짙다.
 * 구슬이 앉으면 그 위에 덮인다.
 */
private fun DrawScope.drawHole(center: Offset, unit: Float) {
    val radius = HOLE_RADIUS * unit
    drawOval(
        HoleLip,
        topLeft = center + Offset(-radius - LIP_LEFT * unit, -radius + LIP_TOP * unit),
        size = Size(radius * 2 + (LIP_LEFT + LIP_RIGHT) * unit, radius * 2 + (LIP_BOTTOM - LIP_TOP) * unit),
    )
    val hole = Path().apply { addOval(Rect(center, radius)) }
    clipPath(hole) {
        // 오른쪽 아래로 갈수록 밝아지는 그라데이션: 왼쪽 위 벽은 깊게 그늘지고 바닥은 빛을 받는다
        drawCircle(
            Brush.linearGradient(
                colors = listOf(HoleShade, HoleWall, HoleFloor),
                start = center - Offset(radius, radius) * DEPTH_REACH,
                end = center + Offset(radius, radius) * DEPTH_REACH,
            ),
            radius,
            center,
        )
        // 안쪽 왼쪽 위 가장자리에 가는 어두운 줄을 더해 벽의 높이를 보여준다
        drawCircle(
            HoleRim,
            radius * RIM_SCALE,
            center + Offset(RIM_SHIFT, RIM_SHIFT) * unit,
            style = Stroke(width = radius * RIM_WIDTH),
        )
        drawCircle(
            HoleGlint,
            radius,
            center + Offset(GLINT_SHIFT, GLINT_SHIFT) * unit,
            style = Stroke(width = radius * GLINT_WIDTH),
        )
    }
}

private fun DrawScope.drawTodayRing(center: Offset, unit: Float) {
    drawCircle(
        TodayRing,
        radius = (HOLE_RADIUS + RING_GAP) * unit,
        center = center,
        style = Stroke(width = RING_WIDTH * unit),
    )
}

private const val BRAND = "bitra"
private const val GROUP = 5
private const val BOARD_CORNER = 24f
private const val BEVEL_WIDTH = 2.6f
private const val HAIRLINE_WIDTH = 0.5f
private const val BEVEL_LIGHT_STOP = 0f
private const val BEVEL_CLEAR_FROM = 0.38f
private const val BEVEL_CLEAR_TO = 0.62f
private const val MONTH_LABEL_SP = 8.5f
private const val DAY_LABEL_SP = 9f
private const val BRAND_SP = 11f
private const val BRAND_SPACING = 1.5f
private const val BRAND_ALPHA = 0.7f
private const val ENGRAVE_SHIFT_X = 0.3f
private const val ENGRAVE_SHIFT_Y = 0.4f
private const val LINE_WIDTH = 0.4f
private const val LINE_FADE = 0.12f
private const val HOLE_RADIUS = 4.2f
private const val FUTURE_DOT = 0.75f
private const val RING_GAP = 1.5f
private const val RING_WIDTH = 0.9f
private const val LIP_LEFT = 0.2f
private const val LIP_RIGHT = 0.5f
private const val LIP_TOP = 0.4f
private const val LIP_BOTTOM = 1.0f
private const val DEPTH_REACH = 0.9f
private const val RIM_SCALE = 0.92f
private const val RIM_SHIFT = 0.55f
private const val RIM_WIDTH = 0.44f
private const val GLINT_SHIFT = 1.1f
private const val GLINT_WIDTH = 0.28f

private val BevelLight = Color(0xD9FFFBF0)
private val BevelClear = Color(0x00FFFBF0)
private val BevelDark = Color(0x40604830)
private val BoardHairline = Color(0x2E604830)
private val Engraving = Color(0xFF7D6446)
private val EngravingLight = Color(0xB3FFFBF2)
private val GroupLine = Color(0x33604830)
private val HoleLip = Color(0xE6FFFCF4)
private val HoleWall = Color(0xFFC2AA82)
private val HoleShade = Color(0xFF6F5536)
private val HoleFloor = Color(0xFFDCCBAA)
private val HoleRim = Color(0x807A5F3E)
private val HoleGlint = Color(0x77FFFCF4)
private val FutureDot = Color(0xFFBBA582)
private val TodayRing = Color(0xFF4A3524)
