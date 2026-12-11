package com.habittracker.bitra.feature.habitdetail

import android.text.format.DateFormat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

/**
 * 달력 칸 하나: 날짜 칩. 담은 날은 나무 칩(누르면 그날 카드), 담지 않은 날은 상아색 칩, 오늘은 짙은 바깥 테,
 * 지금 보는 날은 구리색 테와 후광, 시작 전·앞으로 올 날은 칩 없이 흐린 숫자만. 칸 전체가 누르는 자리이고 칩은 그 안에서 조금 작게 그린다.
 */
@Composable
internal fun DayChip(
    day: LocalDate,
    beads: Int,
    isToday: Boolean,
    upcoming: Boolean,
    selected: Boolean,
    sprites: ChipSprites,
    onSelect: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val done = beads > 0
    val description = dayDescription(day, beads)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .then(if (done) Modifier.clickable(role = Role.Button) { onSelect(day) } else Modifier)
            .dayChipSemantics(description, selected, done),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth(CHIP_SHARE)
                .aspectRatio(1f)
                .drawBehind {
                    // 앞으로 올 날·시작 전 날은 칩 없이 숫자만 (2026-12-11)
                    val radius = (size.minDimension / 2).roundToInt()
                    if (done) drawChipSprite(sprites.wood(radius, day.dayOfMonth))
                    else if (!upcoming) drawChipSprite(sprites.ivory(radius))
                    if (isToday) drawTodayRing()
                    if (selected) drawSelectedMark()
                },
        ) {
            Text(
                text = day.dayOfMonth.toString(),
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = NUMBER_SIZE),
                fontWeight = FontWeight.Medium,
                color = when {
                    done -> WoodInk
                    upcoming -> FadedInk
                    else -> IvoryInk
                },
                modifier = Modifier.offset(y = NUMBER_DROP),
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

private fun Modifier.dayChipSemantics(label: String, selected: Boolean, done: Boolean): Modifier =
    clearAndSetSemantics {
        contentDescription = label
        this.selected = selected
        if (done) role = Role.Button
    }

private const val CHIP_SHARE = 0.82f
private const val DAY_PATTERN_SKELETON = "EEEEMMMd"
private val NUMBER_SIZE = 15.sp
private val NUMBER_DROP = 1.dp
private val IvoryInk = Color(0xFF2B2926)
private val WoodInk = Color(0xFF4A3424)
private val FadedInk = Color(0xFF9B9387)
