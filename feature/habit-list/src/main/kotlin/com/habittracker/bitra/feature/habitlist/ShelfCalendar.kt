package com.habittracker.bitra.feature.habitlist

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.theme.Pretendard
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.WeekFields
import java.util.Locale
import kotlin.math.roundToInt
import java.time.format.TextStyle as DateTextStyle

/**
 * 맨 위 선반에 세워 둔 탁상 달력 (2026-12-22): 달력 화면의 나무판을 줄인 것이다. 이번 달 날짜가 새겨져 있고
 * 일정이 있는 날에는 작은 나무 조각이 걸린다. 판 그림은 `scripts/main/render_props.py calendar` 가 만들고, 치수는 그 출력과 같다.
 * 글자는 그림의 일부라 기기 글자 크기를 따르지 않는다. 읽는 곳은 달력 화면이고, 여기는 누르는 자리 하나다.
 */
@Composable
internal fun ShelfCalendar(calendar: ShelfCalendarUi?, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val board = ImageBitmap.imageResource(R.drawable.shelf_calendar)
    val tag = ImageBitmap.imageResource(R.drawable.shelf_calendar_tag)
    val measurer = rememberTextMeasurer(cacheSize = TEXT_CACHE)
    val locale = LocalConfiguration.current.locales[0]
    val label = stringResource(R.string.habit_list_calendar)
    val month = remember(calendar, locale) { calendar?.let { miniMonth(it, locale) } }
    Canvas(
        modifier = modifier
            .size(ART_WIDTH, ART_HEIGHT)
            .clickable(role = Role.Button, onClick = onOpen)
            .semantics { contentDescription = label },
    ) {
        drawImage(
            image = board,
            dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
            filterQuality = FilterQuality.High,
        )
        if (month != null) drawMonth(month, tag, measurer)
    }
}

/** 판에 새길 이번 달: 제목과 칸(1일 앞의 빈 칸은 null). */
private class MiniMonth(
    val title: String,
    val cells: List<LocalDate?>,
    val today: LocalDate,
    val scheduled: Set<LocalDate>,
) {
    /** 줄 수. 짧은 달도 다섯 줄 간격으로 두어 판을 채운다. */
    val rows: Int get() = maxOf((cells.size + DAYS_IN_WEEK - 1) / DAYS_IN_WEEK, MIN_ROWS)
}

private fun miniMonth(calendar: ShelfCalendarUi, locale: Locale): MiniMonth {
    val month = YearMonth.from(calendar.today)
    val first = WeekFields.of(locale).firstDayOfWeek
    val lead = (month.atDay(1).dayOfWeek.value - first.value + DAYS_IN_WEEK) % DAYS_IN_WEEK
    return MiniMonth(
        title = month.month.getDisplayName(DateTextStyle.FULL_STANDALONE, locale),
        cells = List(lead) { null } + (1..month.lengthOfMonth()).map(month::atDay),
        today = calendar.today,
        scheduled = calendar.scheduledDays,
    )
}

private fun DrawScope.drawMonth(month: MiniMonth, tag: ImageBitmap, measurer: TextMeasurer) {
    val left = PANEL_LEFT.toPx() + PANEL_SIDE.toPx()
    val top = PANEL_TOP.toPx() + GRID_TOP.toPx()
    val cell = Size(
        (PANEL_WIDTH - PANEL_SIDE * 2).toPx() / DAYS_IN_WEEK,
        (PANEL_HEIGHT - GRID_TOP - GRID_BOTTOM).toPx() / month.rows,
    )
    engrave(measurer, month.title, TITLE_TEXT, Offset(left + cell.width * DAYS_IN_WEEK / 2f, top - TITLE_LIFT.toPx()))
    month.cells.forEachIndexed { index, day ->
        if (day == null) return@forEachIndexed
        val center = Offset(
            left + cell.width * (index % DAYS_IN_WEEK + HALF),
            top + cell.height * (index / DAYS_IN_WEEK + HALF),
        )
        if (day == month.today) drawTodayShade(center, cell)
        if (day in month.scheduled) drawTag(tag, center)
        engrave(measurer, day.dayOfMonth.toString(), DAY_TEXT, center)
    }
}

/** 오늘: 달력 화면의 고른 날처럼 옅은 그림자색 바탕. */
private fun DrawScope.drawTodayShade(center: Offset, cell: Size) = drawRoundRect(
    color = TodayShade,
    topLeft = center - Offset(cell.width / 2f, cell.height / 2f),
    size = cell,
    cornerRadius = CornerRadius(TODAY_CORNER.toPx()),
)

private fun DrawScope.drawTag(tag: ImageBitmap, center: Offset) {
    val side = TAG_SIZE.toPx()
    val shift = TAG_SHADOW.toPx()
    drawCircle(TagShadow, radius = side / 2f, center = center + Offset(shift, shift))
    drawImage(
        image = tag,
        dstOffset = IntOffset((center.x - side / 2f).roundToInt(), (center.y - side / 2f).roundToInt()),
        dstSize = IntSize(side.roundToInt(), side.roundToInt()),
        filterQuality = FilterQuality.High,
    )
}

/** 판에 새긴 글자: 글자 아래 턱이 받는 가는 빛. [center] 에 가운데를 맞춘다. */
private fun DrawScope.engrave(measurer: TextMeasurer, text: String, height: Dp, center: Offset) {
    val style = TextStyle(
        fontFamily = Pretendard,
        fontWeight = FontWeight.SemiBold,
        fontSize = height.toSp(),
        color = Ink,
        shadow = Shadow(InkLight, Offset(0f, 1f), blurRadius = 0.5f),
    )
    val layout = measurer.measure(text, style, softWrap = false)
    drawText(layout, topLeft = center - Offset(layout.size.width / 2f, layout.size.height / 2f))
}

/** 받침 앞 모서리에서 판 위 끝까지의 높이와, 그 아래 그림자 여백. */
internal val ShelfCalendarStand = 114.dp
internal val ShelfCalendarBelow = 10.dp

// 그림의 치수: scripts/main/render_props.py calendar 의 출력
private val ART_WIDTH = 140.6.dp
private val ART_HEIGHT = 130.dp
private val PANEL_LEFT = 6.8.dp
private val PANEL_TOP = 6.dp
private val PANEL_WIDTH = 106.9.dp
private val PANEL_HEIGHT = 101.8.dp

private val PANEL_SIDE = 5.dp
private val GRID_TOP = 21.dp
private val GRID_BOTTOM = 3.dp
private val TITLE_LIFT = 9.dp
private val TITLE_TEXT = 9.dp
private val DAY_TEXT = 7.dp
private val TAG_SIZE = 12.dp
private val TAG_SHADOW = 0.8.dp
private val TODAY_CORNER = 3.dp
private const val DAYS_IN_WEEK = 7
private const val MIN_ROWS = 5
private const val HALF = 0.5f

/** 한 달 날짜와 제목. */
private const val TEXT_CACHE = 34
private val Ink = Color(0xFF4A2A1C)
private val InkLight = Color(0x73FFF3DC)
private val TodayShade = Color(0x33301A0A)
private val TagShadow = Color(0x40301A0A)
