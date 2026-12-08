package com.habittracker.bitra.feature.habitdetail

import android.text.format.DateFormat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

/**
 * 달 단위 달력: 연한 무광 오크 판(Poly Haven 나뭇결, CC0, 밝게 보정한 사본)에 날마다 나무 날짜 조각이 걸려 있다.
 * - 구슬을 담은 날: 홈에 구슬이 얹혀 있다(누르면 그날 카드).
 * - 담지 않은 지난 날: 구슬이 빠진 홈.
 * - 오늘 이후·시작한 날 이전: 숫자만 흐리게. 오늘은 진한 테.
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
    val weeks = remember(month, firstDayOfWeek) { monthWeeks(month, firstDayOfWeek) }
    val woodBitmap = ImageBitmap.imageResource(R.drawable.month_token_wood)
    val shape = RoundedCornerShape(BOARD_CORNER)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(BOARD_ELEVATION, shape, ambientColor = ShadowInk, spotColor = ShadowInk)
            .clip(shape)
            .drawWithContent {
                drawContent()
                drawBoardEdge()
            },
    ) {
        Image(
            painter = painterResource(R.drawable.month_token_wood),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize(),
        )
        Box(modifier = Modifier.matchParentSize().background(BoardWash))
        Column(modifier = Modifier.padding(horizontal = BOARD_PADDING, vertical = BOARD_PADDING_VERTICAL)) {
            WeekdayHeader(firstDayOfWeek = firstDayOfWeek, locale = locale)
            weeks.forEach { week ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    week.forEach { day ->
                        DayCell(
                            day = day,
                            beads = day?.let { beadCounts[it] } ?: 0,
                            today = today,
                            startDate = startDate,
                            selected = day != null && day == selectedDay,
                            onSelect = onSelectDay,
                            wood = woodBitmap,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WeekdayHeader(firstDayOfWeek: DayOfWeek, locale: Locale, modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth().padding(bottom = HEADER_GAP)) {
        for (offset in 0 until DAYS_IN_WEEK) {
            Text(
                text = firstDayOfWeek.plus(offset.toLong()).getDisplayName(TextStyle.SHORT, locale),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = BoardInk.copy(alpha = HEADER_ALPHA),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .weight(1f)
                    .clearAndSetSemantics {},
            )
        }
    }
}

@Composable
private fun DayCell(
    day: LocalDate?,
    beads: Int,
    today: LocalDate,
    startDate: LocalDate?,
    selected: Boolean,
    onSelect: (LocalDate) -> Unit,
    wood: ImageBitmap,
    modifier: Modifier = Modifier,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier.height(CELL_HEIGHT)) {
        if (day == null) return@Column
        val done = beads > 0
        val upcoming = day.isAfter(today) || (startDate != null && day.isBefore(startDate))
        val isToday = day == today
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .then(if (done) Modifier.clickable(role = Role.Button) { onSelect(day) } else Modifier)
                .dayCellSemantics(dayDescription(day, beads), selected, done),
        ) {
            // 구슬(또는 구슬이 빠진 홈)은 위에, 날짜는 그 아래에 둔다
            Box(
                modifier = Modifier
                    .padding(top = TOKEN_TOP)
                    .size(TOKEN_SIZE)
                    .drawBehind {
                        when {
                            done -> drawBeadInHole(wood, day.dayOfMonth, selected)
                            // 지났는데 담지 않은 날은 구슬이 빠진 홈만 남고, 오지 않은 날은 아무것도 그리지 않는다
                            !upcoming -> drawEngraved()
                        }
                        if (isToday) drawTodayMark()
                    },
            )
            Text(
                text = day.dayOfMonth.toString(),
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = NUMBER_SIZE),
                fontWeight = if (isToday || done) FontWeight.Medium else FontWeight.Normal,
                color = BoardInk.copy(alpha = if (upcoming) UPCOMING_ALPHA else if (done) 1f else MISSED_ALPHA),
                modifier = Modifier.padding(top = NUMBER_DROP),
            )
        }
    }
}

@Composable
private fun dayDescription(day: LocalDate, beads: Int): String {
    val locale = LocalConfiguration.current.locales[0]
    val formatter = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, DAY_PATTERN_SKELETON), locale)
    }
    val count = if (beads == 0) {
        stringResource(R.string.habit_detail_day_empty)
    } else {
        pluralStringResource(R.plurals.habit_detail_day_beads, beads, beads)
    }
    return "${formatter.format(day)}, $count"
}

private fun Modifier.dayCellSemantics(label: String, selected: Boolean, done: Boolean): Modifier =
    clearAndSetSemantics {
        contentDescription = label
        this.selected = selected
        if (done) role = Role.Button
    }

/** [month] 를 한 주씩(첫 요일부터 7칸) 나눈다. 달 밖의 칸은 null. */
internal fun monthWeeks(month: YearMonth, firstDayOfWeek: DayOfWeek): List<List<LocalDate?>> {
    val lead = (month.atDay(1).dayOfWeek.value - firstDayOfWeek.value + DAYS_IN_WEEK) % DAYS_IN_WEEK
    val cells = List(lead) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
    return cells.chunked(DAYS_IN_WEEK).map { week -> week + List(DAYS_IN_WEEK - week.size) { null } }
}

private const val DAYS_IN_WEEK = 7
private const val DAY_PATTERN_SKELETON = "EEEEMMMd"
private const val HEADER_ALPHA = 0.8f
private const val MISSED_ALPHA = 0.55f
private const val UPCOMING_ALPHA = 0.3f
private val NUMBER_SIZE = 17.sp
private val HEADER_GAP = 8.dp
private val CELL_HEIGHT = 76.dp
private val TOKEN_TOP = 8.dp
private val TOKEN_SIZE = 40.dp
private val NUMBER_DROP = 4.dp
private val BoardWash = Color(0xFFFFF3DC).copy(alpha = 0.22f)
private val BOARD_CORNER = BOARD_CORNER_PX.dp
private val BOARD_ELEVATION = 3.dp
private val BOARD_PADDING = 8.dp
private val BOARD_PADDING_VERTICAL = 14.dp
