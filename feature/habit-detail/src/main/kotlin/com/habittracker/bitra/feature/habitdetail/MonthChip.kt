package com.habittracker.bitra.feature.habitdetail

import android.text.format.DateFormat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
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
 * 달력 칸 하나: 날짜 칩 (2026-12-14 시안, 2026-12-15 개정). 담은 날은 호두색 칩에 밝은 숫자(누르면 그날 카드),
 * 지나간 담지 않은 날은 단풍나무색 칩, 시작 전 날은 한 단계 흐린 칩이다.
 * **아직 오지 않은 날은 칩을 걸지 않고 흐린 숫자만 쓴다.** 오늘 표시는 없다(2026-12-15).
 * 지금 보는 날은 칸 뒤에 깔리는 은은한 영역(연 보기와 같은 표현). 칸 전체가 누르는 자리이고 칩은 그 안에서 조금 작게 그린다.
 */
@Composable
internal fun DayChip(
    day: LocalDate,
    beads: Int,
    isFuture: Boolean,
    isBeforeStart: Boolean,
    selected: Boolean,
    onSelect: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val done = beads > 0
    val chipless = isFuture && !done
    val tone = when {
        done -> ChipTone.Walnut
        isBeforeStart -> ChipTone.Future
        else -> ChipTone.Maple
    }
    val ink = when {
        done -> WalnutInk
        chipless || isBeforeStart -> FadedInk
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
                .then(if (chipless) Modifier else Modifier.chipLook(tone, day.dayOfMonth)),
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
            )
        }
    }
}

/** 칩 그림자·원판·나무 못. 아직 오지 않은 날에는 쓰지 않는다. */
private fun Modifier.chipLook(tone: ChipTone, seed: Int): Modifier {
    // 담은 날은 못이 박힌 도톰한 광택 칩, 담지 않은 날은 못 없는 납작한 칩에 점선 고리 (2026-12-18 시안, 한눈에 구분).
    val done = tone == ChipTone.Walnut
    val elevation = if (done) CHIP_ELEVATION else FLAT_ELEVATION
    return this
        .shadow(elevation, CircleShape, clip = false, ambientColor = ShadowInk, spotColor = ShadowInk)
        .drawWithContent {
            if (done) {
                drawChipDisc(tone, seed)
                drawChipPeg(tone)
            } else {
                drawFlatChip(tone)
            }
            drawContent()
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
private val CHIP_ELEVATION = 3.dp
private val FLAT_ELEVATION = 1.5f.dp
private val WalnutInk = Color(0xFFF1E4CB)
private val MapleInk = Color(0xFF3A2E25)
private val FadedInk = Color(0xFFAE9F86)
