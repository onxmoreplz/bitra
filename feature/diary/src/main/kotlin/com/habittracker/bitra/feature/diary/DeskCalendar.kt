package com.habittracker.bitra.feature.diary

import android.text.format.DateFormat
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconButton
import com.habittracker.bitra.core.designsystem.component.BitraWalnut
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

/** 글이 있는 날들. 컴포즈가 안정된 값으로 보도록 감싼다. */
@Immutable
internal class WrittenDays(val dates: Set<LocalDate>)

/** 달력 카드가 달력 받침(그림 폭 대비)에 꽂혀 보이도록 받침 위로 올리는 정도: 받침 그림 폭의 이 비율. */
private const val STAND_OVERLAP = 0.052f

/** 받침 그림은 카드보다 좁아서, 카드 폭의 이 비율로 그린다 (그림 안 나무토막은 그림 폭의 약 87%). */
private const val STAND_WIDTH = 0.9f
private const val STAND_RATIO = 4f

/**
 * 탁상 달력 (2026-12-21 시안 "일기 작성"): 흰 종이 달력 카드가 오크 받침에 꽂혀 있다.
 * 카드는 실제 종이처럼 옅은 그림자와 받침 위 어둠을 두고, 받침은 만들어 둔 사진 같은 그림이다.
 * [onSelect] 가 null 이면 보기만 한다(글 화면). [onPrevious]/[onNext] 가 null 이면 달 넘기기 화살표를 숨긴다.
 */
@Composable
internal fun DeskCalendar(
    month: YearMonth,
    today: LocalDate,
    selected: LocalDate,
    written: WrittenDays,
    modifier: Modifier = Modifier,
    onSelect: ((LocalDate) -> Unit)? = null,
    onPrevious: (() -> Unit)? = null,
    onNext: (() -> Unit)? = null,
    canGoPrevious: Boolean = false,
    canGoNext: Boolean = false,
) {
    Column(modifier = modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        CalendarCard(
            month = month,
            today = today,
            selected = selected,
            written = written,
            onSelect = onSelect,
            nav = MonthNav(onPrevious, onNext, canGoPrevious, canGoNext),
        )
        Image(
            painter = painterResource(R.drawable.diary_desk_stand),
            contentDescription = null,
            contentScale = ContentScale.FillWidth,
            modifier = Modifier
                .fillMaxWidth(CARD_FRACTION * STAND_WIDTH)
                .aspectRatio(STAND_RATIO)
                // 받침 윗면이 카드 아래쪽을 덮도록 위로 끌어올린다 (아래 여백은 그만큼 줄인다)
                .layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints)
                    val lift = (placeable.width * STAND_OVERLAP).toInt()
                    layout(placeable.width, placeable.height - lift) { placeable.place(0, -lift) }
                },
        )
    }
}

private class MonthNav(
    val onPrevious: (() -> Unit)?,
    val onNext: (() -> Unit)?,
    val canGoPrevious: Boolean,
    val canGoNext: Boolean,
)

@Composable
private fun CalendarCard(
    month: YearMonth,
    today: LocalDate,
    selected: LocalDate,
    written: WrittenDays,
    onSelect: ((LocalDate) -> Unit)?,
    nav: MonthNav,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth(CARD_FRACTION)
            .shadow(
                elevation = CardElevation,
                shape = CardShape,
                ambientColor = CardAmbient,
                spotColor = CardSpot,
            )
            .clip(CardShape)
            .background(Brush.verticalGradient(listOf(PaperTop, PaperBottom)))
            // 받침에 꽂힌 곳은 받침 쪽으로 갈수록 살짝 어두워진다
            .drawWithContent {
                drawContent()
                drawRect(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, SlotShadeColor),
                        startY = size.height - SlotShade.toPx(),
                        endY = size.height,
                    ),
                )
            }
            .padding(start = CardSide, end = CardSide, top = CardTop, bottom = CardBottom),
    ) {
        CalendarHeader(month = month, nav = nav)
        CalendarWeeks(month = month, today = today, selected = selected, written = written, onSelect = onSelect)
    }
}

@Composable
private fun CalendarHeader(month: YearMonth, nav: MonthNav) {
    val locale = Locale.getDefault()
    val label = remember(month, locale) {
        month.format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "MMMM"), locale))
    }
    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.align(Alignment.Center),
        ) {
            if (nav.onPrevious != null) {
                BitraIconButton(
                    icon = BitraIcon.Back,
                    contentDescription = stringResource(R.string.diary_previous_month),
                    onClick = nav.onPrevious,
                    enabled = nav.canGoPrevious,
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.titleLarge,
                color = WalnutInk,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = HeaderGap),
            )
            if (nav.onNext != null) {
                BitraIconButton(
                    icon = BitraIcon.Forward,
                    contentDescription = stringResource(R.string.diary_next_month),
                    onClick = nav.onNext,
                    enabled = nav.canGoNext,
                )
            }
        }
        Text(
            text = month.year.toString(),
            style = MaterialTheme.typography.bodyMedium,
            color = YearInk,
            modifier = Modifier.align(Alignment.CenterEnd),
        )
    }
}

@Composable
private fun CalendarWeeks(
    month: YearMonth,
    today: LocalDate,
    selected: LocalDate,
    written: WrittenDays,
    onSelect: ((LocalDate) -> Unit)?,
) {
    val locale = Locale.getDefault()
    val firstDay = remember(locale) { WeekFields.of(locale).firstDayOfWeek }
    val weeks = remember(month, firstDay) { monthWeeks(month, firstDay) }
    Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
        for (offset in 0 until DAYS_IN_WEEK) {
            Text(
                text = firstDay.plus(offset.toLong()).getDisplayName(TextStyle.SHORT, locale),
                style = MaterialTheme.typography.labelMedium,
                color = YearInk,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f).padding(bottom = 6.dp),
            )
        }
    }
    HorizontalDivider(color = RuleInk)
    weeks.forEach { week ->
        Row(modifier = Modifier.fillMaxWidth().height(RowHeight)) {
            week.forEach { date ->
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    if (date != null) {
                        CardDay(
                            date = date,
                            isSelected = date == selected,
                            isToday = date == today,
                            isFuture = date > today,
                            hasEntry = date in written.dates,
                            onClick = onSelect?.let { select -> { select(date) } },
                        )
                    }
                }
            }
        }
    }
}

/** 한 칸: 숫자, 고른 날은 호두색 원(글자 흰색), 글 있는 날은 숫자 아래 작은 구슬 점. */
@Composable
private fun CardDay(
    date: LocalDate,
    isSelected: Boolean,
    isToday: Boolean,
    isFuture: Boolean,
    hasEntry: Boolean,
    onClick: (() -> Unit)?,
) {
    val clickable = if (onClick != null && !isFuture) {
        Modifier.clickable(role = Role.Button, onClick = onClick)
    } else {
        Modifier
    }
    val selectedCircle = Modifier.shadow(SelectedLift, CircleShape).background(BitraWalnut, CircleShape)
    Box(contentAlignment = Alignment.Center, modifier = clickable.size(DayTouch)) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(DayCircle)
                .then(if (isSelected) selectedCircle else Modifier),
        ) {
            Text(
                text = date.dayOfMonth.toString(),
                style = MaterialTheme.typography.bodyLarge,
                color = when {
                    isSelected -> Color.White
                    isFuture -> FutureNumber
                    isToday -> BitraWalnut
                    else -> WalnutInk
                },
            )
        }
        if (hasEntry && !isSelected) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .size(DotSize)
                    .background(
                        Brush.radialGradient(listOf(DotHighlight, DotBody), center = DotHighlightCenter),
                        CircleShape,
                    ),
            )
        }
    }
}

private const val CARD_FRACTION = 0.84f
private const val DAYS_IN_WEEK = 7
private val CardShape = RoundedCornerShape(2.dp)
private val CardElevation = 12.dp
private val CardSide = 18.dp
private val CardTop = 14.dp
private val CardBottom = 26.dp
private val SlotShade = 30.dp
private val HeaderGap = 4.dp
private val RowHeight = 40.dp
private val DayTouch = 40.dp
private val DayCircle = 32.dp
private val DotSize = 6.dp
private val SelectedLift = 3.dp
private val CardAmbient = Color(0x40000000)
private val CardSpot = Color(0x59000000)
private val SlotShadeColor = Color(0x14000000)
private val PaperTop = Color(0xFFFFFEFC)
private val PaperBottom = Color(0xFFF7F5F0)
private val YearInk = Color(0xFF9A9186)
private val RuleInk = Color(0xFFE4DED3)
private val FutureNumber = Color(0xFFB9B1A6)
private val DotHighlightCenter = Offset(2f, 2f)
private val DotHighlight = Color(0xFFE7C9A4)
private val DotBody = Color(0xFFB88C62)
