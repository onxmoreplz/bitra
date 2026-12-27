package com.habittracker.bitra.core.designsystem.component

import android.text.format.DateFormat
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.theme.DayNight
import com.habittracker.bitra.core.designsystem.theme.NightTones
import com.habittracker.bitra.core.designsystem.theme.textDp
import java.text.DateFormatSymbols
import java.time.LocalTime
import java.util.Locale
import kotlin.math.abs

/**
 * 돌려서 고르는 시각 (2026-12-16 시안): 가운데 줄에 옅은 띠를 깔고 오전·오후 | 시 : 분 세 바퀴를 둔다.
 * 24시간 표기 기기는 오전·오후 바퀴 없이 0~23시. 오전·오후가 앞인지 뒤인지는 기기 언어를 따른다 (한국어 앞, 영어 뒤).
 * 분은 [MINUTE_STEP] 분 단위다. 바퀴가 멈췄을 때만 [onTimeChange] 를 부른다.
 */
@Composable
fun TimeWheel(
    time: LocalTime,
    onTimeChange: (LocalTime) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val is24Hour = remember(context) { DateFormat.is24HourFormat(context) }
    val locale = Locale.getDefault()
    val periodFirst = remember(locale) { DateFormat.getBestDateTimePattern(locale, "hm").trimStart().startsWith("a") }
    val periods = remember(locale) { WheelLabels(DateFormatSymbols.getInstance(locale).amPmStrings.toList()) }
    val hours = remember(is24Hour) {
        WheelLabels(if (is24Hour) (0 until HOURS_PER_DAY).map(::twoDigits) else (1..HALF_DAY).map(::twoDigits))
    }
    val minutes = remember { WheelLabels((0 until MINUTES_PER_HOUR step MINUTE_STEP).map(::twoDigits)) }
    val current by rememberUpdatedState(time)
    val pm = time.hour >= HALF_DAY
    val hourIndex = if (is24Hour) time.hour else (time.hour + HALF_DAY - 1) % HALF_DAY

    val periodWheel: @Composable () -> Unit = {
        Wheel(
            labels = periods,
            selected = if (pm) 1 else 0,
            cyclic = false,
            onSelect = { onTimeChange(current.withHour(current.hour % HALF_DAY + it * HALF_DAY)) },
        )
    }
    Box(contentAlignment = Alignment.Center, modifier = modifier.fillMaxWidth().height(ROW_HEIGHT * VISIBLE_ROWS)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(ROW_HEIGHT)
                .background(WheelBand.now, RoundedCornerShape(BAND_CORNER)),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (!is24Hour && periodFirst) {
                periodWheel()
                PeriodDivider()
            }
            Wheel(
                labels = hours,
                selected = hourIndex,
                cyclic = true,
                onSelect = { onTimeChange(current.withHour(hourFor(it, is24Hour, current))) },
            )
            Separator(":")
            Wheel(
                labels = minutes,
                selected = time.minute / MINUTE_STEP,
                cyclic = true,
                onSelect = { onTimeChange(current.withMinute(it * MINUTE_STEP)) },
            )
            if (!is24Hour && !periodFirst) {
                PeriodDivider()
                periodWheel()
            }
        }
    }
}

/** 바퀴 하나. [cyclic] 이면 끝에서 처음으로 이어진다 (시·분). 아니면 위아래에 빈 줄을 둔다 (오전·오후). */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Wheel(
    labels: WheelLabels,
    selected: Int,
    cyclic: Boolean,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    width: Dp = COLUMN_WIDTH,
) {
    val size = labels.values.size
    val count = if (cyclic) size * CYCLES else size + 2
    // 가운데 줄 = 맨 위에 보이는 줄 + 1
    val firstFor = { value: Int -> if (cyclic) (CYCLES / 2) * size + value - 1 else value }
    val state = rememberLazyListState(initialFirstVisibleItemIndex = firstFor(selected))
    val centerItem by remember(state) { derivedStateOf { state.centerItem() } }
    val valueAt = { item: Int -> if (cyclic) item % size else item - 1 }
    val currentSelected by rememberUpdatedState(selected)
    val currentOnSelect by rememberUpdatedState(onSelect)

    // 손을 떼고 바퀴가 멈추면 가운데 값을 알린다
    LaunchedEffect(state) {
        snapshotFlow { state.isScrollInProgress }.collect { scrolling ->
            val value = valueAt(state.centerItem())
            if (!scrolling && value in 0 until size && value != currentSelected) currentOnSelect(value)
        }
    }
    // 바깥에서 값이 바뀌면(예: 다시 그리기) 가장 가까운 같은 값으로 옮긴다
    LaunchedEffect(selected) {
        val shown = valueAt(state.centerItem())
        if (!state.isScrollInProgress && shown != selected) {
            // 이어지는 바퀴는 위·아래 중 가까운 쪽으로 돈다
            val delta = if (cyclic) ((selected - shown) % size + size + size / 2) % size - size / 2
            else selected - shown
            state.scrollToItem((state.firstVisibleItemIndex + delta).coerceIn(0, count - VISIBLE_ROWS))
        }
    }
    LazyColumn(
        state = state,
        flingBehavior = rememberSnapFlingBehavior(lazyListState = state),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .width(width)
            .height(ROW_HEIGHT * VISIBLE_ROWS)
            .semantics { stateDescription = labels.values.getOrElse(valueAt(centerItem)) { "" } },
    ) {
        items(count) { item ->
            val value = valueAt(item)
            WheelRow(label = labels.values.getOrNull(value), isCenter = item == centerItem)
        }
    }
}

/** 바퀴 한 개의 글자 목록. 바뀌지 않음을 Compose 에 알려 쓸데없이 다시 그리지 않게 한다. */
@Immutable
private class WheelLabels(val values: List<String>)

/** 바퀴의 한 줄. 가운데 줄만 크고 짙게, 나머지는 옅게. [label] 이 null 이면 빈 줄. */
@Composable
private fun WheelRow(label: String?, isCenter: Boolean) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.height(ROW_HEIGHT).fillMaxWidth()) {
        if (label != null) {
            Text(
                text = label,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = if (isCenter) CENTER_TEXT else SIDE_TEXT,
                    fontWeight = if (isCenter) FontWeight.Medium else FontWeight.Normal,
                ),
                color = if (isCenter) MaterialTheme.colorScheme.onBackground else SideInk.now,
            )
        }
    }
}

/** 시 바퀴의 [index] 번째 줄이 뜻하는 0~23시. 12시간 표기면 지금의 오전·오후를 지킨다. */
private fun hourFor(index: Int, is24Hour: Boolean, current: LocalTime): Int {
    if (is24Hour) return index
    val pmOffset = if (current.hour >= HALF_DAY) HALF_DAY else 0
    return (index + 1) % HALF_DAY + pmOffset
}

/** 보이는 줄 가운데에 가장 가까운 줄. 줄이 아직 배치되지 않았으면 맨 위 + 1. */
private fun LazyListState.centerItem(): Int {
    val info = layoutInfo
    val middle = (info.viewportStartOffset + info.viewportEndOffset) / 2
    return info.visibleItemsInfo.minByOrNull { abs(it.offset + it.size / 2 - middle) }?.index
        ?: (firstVisibleItemIndex + 1)
}

@Composable
private fun Separator(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge.copy(fontSize = CENTER_TEXT, fontWeight = FontWeight.Medium),
        textAlign = TextAlign.Center,
        modifier = Modifier.width(SEPARATOR_WIDTH),
    )
}

@Composable
private fun PeriodDivider() {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.width(SEPARATOR_WIDTH)) {
        Box(modifier = Modifier.width(1.dp).height(DIVIDER_HEIGHT).background(DividerInk.now))
    }
}

private fun twoDigits(value: Int): String = value.toString().padStart(2, '0')

/** 분 바퀴의 간격 (2026-12-16 시안: 20 · 30 · 40). */
private const val MINUTE_STEP = 10
private const val MINUTES_PER_HOUR = 60
private const val HOURS_PER_DAY = 24
private const val HALF_DAY = 12
private const val VISIBLE_ROWS = 3
/** 이어지는 바퀴를 흉내 내려고 값 목록을 이만큼 되풀이하고 가운데에서 시작한다. */
private const val CYCLES = 200
private val ROW_HEIGHT = 36.dp
private val COLUMN_WIDTH = 64.dp
private val SEPARATOR_WIDTH = 24.dp
private val DIVIDER_HEIGHT = 20.dp
private val BAND_CORNER = 10.dp
private val CENTER_TEXT = 20.textDp
private val SIDE_TEXT = 17.textDp
private val WheelBand = DayNight(Color(0xFFF8F6F1), NightTones.Dish)
private val SideInk = DayNight(Color(0xFFBDB8B3), Color(0xFF9B938A))
private val DividerInk = DayNight(Color(0xFFDDD8D2), Color(0xFF8B847C))
