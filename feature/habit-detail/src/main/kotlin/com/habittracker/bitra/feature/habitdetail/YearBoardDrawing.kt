package com.habittracker.bitra.feature.habitdetail

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import com.habittracker.bitra.core.designsystem.theme.Pretendard
import com.habittracker.bitra.core.designsystem.theme.textDp
import com.habittracker.bitra.core.designsystem.component.drawCentered
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.format.TextStyle as DateTextStyle
import java.util.Locale

/*
 * 한 해 보기 판 그리기 (2026-12-11 시안 "연 보기", 2026-12-22 실사 렌더링).
 * 오크 판([drawWoodBoard]) → 새긴 글자 → 5줄마다 가는 줄 → 칸마다 뚫은 홈 → 담은 날의 구슬. 단위는 판 단위([YearBoardGrid]).
 */

/** 판에 새긴 글자: 아래쪽에 밝은 턱을 먼저 그리고 그 위에 어두운 글자를 얹는다. */
internal fun DrawScope.drawLabels(textMeasurer: TextMeasurer, unit: Float) {
    val locale = Locale.getDefault()
    val monthStyle = TextStyle(
        fontFamily = Pretendard,
        color = Engraving,
        fontSize = MONTH_LABEL_DP.textDp,
        fontWeight = FontWeight.SemiBold,
    )
    val dayStyle = monthStyle.copy(fontSize = DAY_LABEL_DP.textDp)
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
        // drawLine 이 아니라 네모로 채운다: 글자 뒤에 그러데이션 가는 선을 그으면 소프트웨어 GPU 에뮬레이터가 굳었다 (2026-12-22)
        drawRect(groove, Offset(left, y - stroke / 2), Size(right - left, stroke))
        drawRect(ledge, Offset(left, y + stroke / 2), Size(right - left, stroke))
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

/** 연 보기의 작은 그림들: 홈, 홈에 앉은 흰 원목 구슬(결이 다른 몇 알), 오늘의 고리. */
@Immutable
internal class YearArt(
    val hole: ImageBitmap,
    val beads: List<ImageBitmap>,
    val todayRing: ImageBitmap,
)

@Composable
internal fun rememberYearArt(): YearArt {
    val resources = LocalContext.current.resources
    return remember(resources) {
        fun load(id: Int) = ImageBitmap.imageResource(resources, id)
        YearArt(
            hole = load(R.drawable.year_hole),
            beads = listOf(
                R.drawable.year_bead_1, R.drawable.year_bead_2, R.drawable.year_bead_3, R.drawable.year_bead_4,
            ).map(::load),
            todayRing = load(R.drawable.year_today_ring),
        )
    }
}

internal fun DrawScope.drawDays(year: Int, beadDays: BeadDays, today: LocalDate, art: YearArt, unit: Float) {
    // 구슬 그림자가 아래 칸으로 드리우므로 위 → 아래, 왼쪽 → 오른쪽 순서로 그린다
    for (day in 1..YearBoardGrid.DAYS) {
        for (month in 1..YearBoardGrid.MONTHS) {
            if (day > YearMonth.of(year, month).lengthOfMonth()) continue
            val date = LocalDate.of(year, month, day)
            val bead = art.beads[(month * YearBoardGrid.DAYS + day) % art.beads.size].takeIf { date in beadDays }
            drawDay(date, today, bead, art, unit)
        }
    }
}

/** 하루: 홈 → (오늘이면) 둘레의 고리 → (담았으면) 구슬. 앞으로 올 날은 아직 뚫지 않은 자리라 작은 송곳 자국만 있다. */
private fun DrawScope.drawDay(date: LocalDate, today: LocalDate, bead: ImageBitmap?, art: YearArt, unit: Float) {
    val center = YearBoardGrid.center(date.monthValue, date.dayOfMonth) * unit
    val hole = Size(HOLE_ART, HOLE_ART) * unit
    drawCentered(art.hole, center, if (date.isAfter(today)) hole * FUTURE_SCALE else hole)
    if (date == today) drawCentered(art.todayRing, center, Size(RING_ART, RING_ART) * unit)
    if (bead != null) drawCentered(bead, center, Size(BEAD_ART, BEAD_ART) * unit)
}

private const val GROUP = 5
private const val MONTH_LABEL_DP = 8.5f
private const val DAY_LABEL_DP = 9f
private const val ENGRAVE_SHIFT_X = 0.3f
private const val ENGRAVE_SHIFT_Y = 0.4f
private const val LINE_WIDTH = 0.4f
private const val LINE_FADE = 0.12f

// 그림 한 장의 크기 (판 단위). 홈 반지름은 4.2, 구슬 반지름은 5.1 이고 나머지는 그림자·이음 자리다
private const val HOLE_ART = 16f
private const val BEAD_ART = 26f
private const val RING_ART = 18f
private const val FUTURE_SCALE = 0.26f

private val Engraving = Color(0xFF674B2E)
private val EngravingLight = Color(0x80FFF3DC)
private val GroupLine = Color(0x59553A20)
