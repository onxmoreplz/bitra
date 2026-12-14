package com.habittracker.bitra.feature.habitdetail

import android.text.format.DateFormat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * 달력 칸 하나: 날짜 칩 (2026-12-14 시안). 모든 날에 칩이 있다. 담은 날은 호두색 칩에 밝은 숫자(누르면 그날 카드),
 * 나머지 날은 단풍나무색 칩이고, 시작 전·앞으로 올 날만 숫자를 흐리게 한다.
 * 오늘은 숫자 아래 붉은 작은 "today" 글자, 지금 보는 날은 칸 뒤에 깔리는 은은한 영역(연 보기와 같은 표현). 칸 전체가 누르는 자리이고 칩은 그 안에서 조금 작게 그린다.
 */
@Composable
internal fun DayChip(
    day: LocalDate,
    beads: Int,
    isToday: Boolean,
    upcoming: Boolean,
    selected: Boolean,
    onSelect: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val done = beads > 0
    val tone = when {
        done -> ChipTone.Walnut
        upcoming -> ChipTone.Future
        else -> ChipTone.Maple
    }
    val ink = when {
        done -> WalnutInk
        upcoming -> FadedInk
        else -> MapleInk
    }
    val description = dayDescription(day, beads)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .then(if (selected) Modifier.drawBehind { drawSelectionArea() } else Modifier)
            .then(if (done) Modifier.clickable(role = Role.Button) { onSelect(day) } else Modifier)
            .dayChipSemantics(description, selected, done),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth(CHIP_SHARE)
                .aspectRatio(1f)
                .shadow(CHIP_ELEVATION, CircleShape, clip = false, ambientColor = ShadowInk, spotColor = ShadowInk)
                .drawWithContent {
                    drawChipDisc(tone, day.dayOfMonth)
                    drawChipPeg(tone)
                    drawContent()
                },
        ) {
            Text(
                text = day.dayOfMonth.toString(),
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = NUMBER_SIZE,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
                ),
                fontWeight = FontWeight.Medium,
                color = ink,
                modifier = if (isToday) Modifier.offset(y = -TODAY_LIFT) else Modifier,
            )
            if (isToday) {
                Text(
                    text = stringResource(R.string.habit_detail_today),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = TODAY_SIZE,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                    fontWeight = FontWeight.SemiBold,
                    color = if (done) TodayOnDark else TodayInk,
                    modifier = Modifier.offset(y = TODAY_DROP),
                )
            }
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

private const val CHIP_SHARE = 0.80f
private const val DAY_PATTERN_SKELETON = "EEEEMMMd"
private val NUMBER_SIZE = 18.sp
private val TODAY_SIZE = 8.sp
private val TODAY_LIFT = 3.dp
private val TODAY_DROP = 10.dp
private val TodayInk = Color(0xFFB5483B)
private val TodayOnDark = Color(0xFFFFB3A6)
private val CHIP_ELEVATION = 3.dp
private val WalnutInk = Color(0xFFF1E4CB)
private val MapleInk = Color(0xFF3A2E25)
private val FadedInk = Color(0xFFCDBE9F)
