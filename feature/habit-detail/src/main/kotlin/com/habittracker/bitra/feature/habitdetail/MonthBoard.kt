package com.habittracker.bitra.feature.habitdetail

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

/**
 * 달 단위 달력 (2026-12-14 시안 "월별 조회", 담백하게 덜어냄): 화면 너비의 92% 쯤 되는 세로 결 오크 판에 요일 머리줄과
 * 날짜 칩이 걸려 있다. 판 아래 선반은 없고 판은 둥근 모서리와 부드러운 그림자만 가진다.
 * 판 위쪽에 범례 한 줄(수행한 날·놓친 날·도래하지 않은 날, 2026-12-18)이 있다.
 * - 구슬을 담은 날: 못이 박힌 광택 호두색 칩 (누르면 아래 시트가 그날로 바뀐다).
 * - 담지 않은 날: 못 없는 납작한 크림색 칩에 점선 고리. 시작 전·앞으로 올 날은 숫자만 흐리게. 오늘은 숫자 아래 점, 지금 보는 날은 칸 뒤 은은한 영역.
 * 한 주의 첫 요일은 기기 지역 설정을 따른다.
 */
@Composable
internal fun MonthBoard(
    month: YearMonth,
    beadCounts: BeadCounts,
    today: LocalDate,
    startDate: LocalDate?,
    selectedDay: LocalDate?,
    onSelectDay: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    val firstDayOfWeek = remember(locale) { WeekFields.of(locale).firstDayOfWeek }
    val weeks = remember(month, firstDayOfWeek) { monthWeeks(month, firstDayOfWeek).map(::MonthWeek) }
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth(BOARD_SHARE)
                .shadow(BOARD_ELEVATION, BoardShape, clip = false)
                .boardThickness(BOARD_CORNER)
                .clip(BoardShape)
                .drawWithContent {
                    drawContent()
                    drawBoardShade()
                },
        ) {
            Image(
                painter = painterResource(R.drawable.month_oak_board),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
            Column(modifier = Modifier.padding(BOARD_SIDE, BOARD_TOP, BOARD_SIDE, BOARD_BOTTOM)) {
                MonthLegend(modifier = Modifier.padding(bottom = LEGEND_GAP))
                WeekdayHeader(firstDayOfWeek = firstDayOfWeek, locale = locale)
                weeks.forEach { week ->
                    WeekRow(
                        week = week,
                        beadCounts = beadCounts,
                        today = today,
                        startDate = startDate,
                        selectedDay = selectedDay,
                        onSelectDay = onSelectDay,
                    )
                }
            }
        }
    }
}

@Composable
private fun WeekRow(
    week: MonthWeek,
    beadCounts: BeadCounts,
    today: LocalDate,
    startDate: LocalDate?,
    selectedDay: LocalDate?,
    onSelectDay: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier.fillMaxWidth()) {
        week.days.forEach { day ->
            val cell = Modifier.weight(1f).aspectRatio(CELL_ASPECT)
            if (day == null) {
                Spacer(modifier = cell)
            } else {
                DayChip(
                    day = day,
                    beads = beadCounts[day],
                    isFuture = day.isAfter(today),
                    isBeforeStart = startDate != null && day.isBefore(startDate),
                    selected = day == selectedDay,
                    onSelect = onSelectDay,
                    modifier = cell,
                )
            }
        }
    }
}

/** 요일 머리줄: 판에 새긴 듯한 짙은 갈색 글자. */
@Composable
private fun WeekdayHeader(firstDayOfWeek: DayOfWeek, locale: Locale, modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth().padding(bottom = HEADER_GAP)) {
        for (offset in 0 until DAYS_IN_WEEK) {
            Text(
                text = firstDayOfWeek.plus(offset.toLong()).getDisplayName(TextStyle.SHORT, locale),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = EngraveInk,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .weight(1f)
                    .clearAndSetSemantics {},
            )
        }
    }
}

/** 한 주(첫 요일부터 7칸). 달 밖의 칸은 null. Compose 가 안정적으로 다루도록 목록을 감싼다. */
@Immutable
internal class MonthWeek(val days: List<LocalDate?>)

/** [month] 를 한 주씩(첫 요일부터 7칸) 나눈다. 달 밖의 칸은 null. */
internal fun monthWeeks(month: YearMonth, firstDayOfWeek: DayOfWeek): List<List<LocalDate?>> {
    val lead = (month.atDay(1).dayOfWeek.value - firstDayOfWeek.value + DAYS_IN_WEEK) % DAYS_IN_WEEK
    val cells = List(lead) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
    return cells.chunked(DAYS_IN_WEEK).map { week -> week + List(DAYS_IN_WEEK - week.size) { null } }
}

private const val DAYS_IN_WEEK = 7
private const val BOARD_SHARE = 0.92f
private const val CELL_ASPECT = 0.72f
private val BOARD_CORNER = 10.dp
private val BoardShape = RoundedCornerShape(BOARD_CORNER)
private val BOARD_ELEVATION = 12.dp
private val BOARD_SIDE = 9.dp
private val BOARD_TOP = 18.dp
private val BOARD_BOTTOM = 12.dp
private val HEADER_HEIGHT = 24.dp
private val HEADER_GAP = 17.dp
private val LEGEND_HEIGHT = 18.dp
private val LEGEND_GAP = 14.dp
private val EngraveInk = Color(0xFF4A3424)

/** 판 하나가 차지하는 높이: [width] 는 판을 놓을 칸의 너비, [weeks] 는 그 달의 주 수. 화면이 낮은지 가늠하는 데 쓴다. */
internal fun monthBoardHeight(width: Dp, weeks: Int): Dp {
    val cellWidth = (width * BOARD_SHARE - BOARD_SIDE * 2) / DAYS_IN_WEEK
    val head = BOARD_TOP + LEGEND_HEIGHT + LEGEND_GAP + HEADER_HEIGHT + HEADER_GAP
    return head + cellWidth / CELL_ASPECT * weeks + BOARD_BOTTOM
}
