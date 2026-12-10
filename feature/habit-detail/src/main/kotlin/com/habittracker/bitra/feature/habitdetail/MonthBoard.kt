package com.habittracker.bitra.feature.habitdetail

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.OakShelfFrontImage
import com.habittracker.bitra.core.designsystem.component.OakShelfTopImage
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

/**
 * 달 단위 달력 (2026-12-11 시안 "월별 조회"): 화면 너비의 3/4쯤 되는 세로 결 오크 판에 요일 머리줄과 날짜 칩이 걸려 있고,
 * 판 아래에 더 넓은 오크 선반이 받친다 (선반 위에는 화분·연필·황동 판, [MonthDecor]).
 * - 구슬을 담은 날: 따뜻한 나무 칩 (누르면 아래 시트가 그날로 바뀐다).
 * - 담지 않은 날: 상아색 칩. 시작 전·앞으로 올 날은 숫자만 흐리게. 오늘은 바깥에 진한 테.
 * 한 주의 첫 요일은 기기 지역 설정을 따른다. 판의 아랫부분은 화분이 설 자리로 비워 둔다.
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
    val wood = ImageBitmap.imageResource(R.drawable.month_oak_chip)
    Box(modifier = modifier.fillMaxWidth()) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(BOARD_SHARE)
                    .shadow(BOARD_ELEVATION, BoardShape, ambientColor = ShadowInk, spotColor = ShadowInk)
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
                Column(modifier = Modifier.padding(start = BOARD_SIDE, top = BOARD_TOP, end = BOARD_SIDE)) {
                    WeekdayHeader(firstDayOfWeek = firstDayOfWeek, locale = locale)
                    weeks.forEach { week ->
                        WeekRow(
                            week = week,
                            beadCounts = beadCounts,
                            today = today,
                            startDate = startDate,
                            selectedDay = selectedDay,
                            wood = wood,
                            onSelectDay = onSelectDay,
                        )
                    }
                    // 화분이 서는 자리
                    Spacer(modifier = Modifier.fillMaxWidth().aspectRatio(FREE_ASPECT))
                }
            }
            MonthLedge()
        }
        MonthDecor(modifier = Modifier.matchParentSize())
    }
}

@Composable
private fun WeekRow(
    week: MonthWeek,
    beadCounts: BeadCounts,
    today: LocalDate,
    startDate: LocalDate?,
    selectedDay: LocalDate?,
    wood: ImageBitmap,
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
                    isToday = day == today,
                    upcoming = day.isAfter(today) || (startDate != null && day.isBefore(startDate)),
                    selected = day == selectedDay,
                    wood = wood,
                    onSelect = onSelectDay,
                    modifier = cell,
                )
            }
        }
    }
}

/** 요일 머리줄: 판에 새긴 듯 짙은 갈색 글자에 아래로 옅은 빛만 둔다. */
@Composable
private fun WeekdayHeader(firstDayOfWeek: DayOfWeek, locale: Locale, modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth().padding(bottom = HEADER_GAP)) {
        for (offset in 0 until DAYS_IN_WEEK) {
            Text(
                text = firstDayOfWeek.plus(offset.toLong()).getDisplayName(TextStyle.SHORT, locale),
                style = MaterialTheme.typography.bodyMedium.copy(
                    shadow = Shadow(color = EngraveLight, offset = Offset(0f, 1f), blurRadius = 0f),
                ),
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

/** 판 아래 선반: 윗면(안쪽)과 앞면 두 장의 오크. 판보다 조금 넓다. */
@Composable
private fun MonthLedge(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth(LEDGE_SHARE)
            .shadow(LEDGE_ELEVATION, LedgeShape, ambientColor = ShadowInk, spotColor = ShadowInk)
            .clip(LedgeShape),
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(LEDGE_TOP_HEIGHT)) {
            OakShelfTopImage(modifier = Modifier.matchParentSize())
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Brush.verticalGradient(listOf(LedgeBackShade, Color.Transparent))),
            )
        }
        Box(modifier = Modifier.fillMaxWidth().height(LEDGE_FRONT_HEIGHT)) {
            OakShelfFrontImage(modifier = Modifier.matchParentSize())
            Box(modifier = Modifier.matchParentSize().background(LedgeFrontShade))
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

internal val LEDGE_TOP_HEIGHT = 10.dp
internal val LEDGE_FRONT_HEIGHT = 15.dp
private const val DAYS_IN_WEEK = 7
private const val BOARD_SHARE = 0.74f
private const val LEDGE_SHARE = 0.79f
private const val CELL_ASPECT = 0.846f
private const val FREE_ASPECT = 3.0f
private val BoardShape = RoundedCornerShape(2.dp)
private val LedgeShape = RoundedCornerShape(2.dp)
private val BOARD_ELEVATION = 6.dp
private val LEDGE_ELEVATION = 4.dp
private val BOARD_SIDE = 12.dp
private val BOARD_TOP = 12.dp
private val HEADER_GAP = 8.dp
private val EngraveInk = Color(0xFF3A2A1C)
private val EngraveLight = Color.White.copy(alpha = 0.25f)
private val LedgeBackShade = Color(0xFF2A1C10).copy(alpha = 0.16f)
private val LedgeFrontShade = Color(0xFF2A1C10).copy(alpha = 0.06f)
