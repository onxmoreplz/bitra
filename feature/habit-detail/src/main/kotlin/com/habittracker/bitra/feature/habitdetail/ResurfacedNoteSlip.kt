package com.habittracker.bitra.feature.habitdetail

import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.domain.ResurfacedNote
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * 구슬을 담을 때 가끔 뜨는 옛 메모 한 조각 (2026-12-15): "47일 전 · 10월 29일 / 비 왔지만 그래도 갔다".
 * 메모는 [PaperSlip] (포춘 메모 시트와 같은 종이)로 보이고, 누르면 그날 기록을 연다.
 * 사라질 때도 내용이 남아 있도록 마지막으로 보인 메모를 기억한다.
 */
@Composable
internal fun ResurfacedNoteSlip(
    note: ResurfacedNote?,
    ordinal: Int,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var lastNote by remember { mutableStateOf<ResurfacedNote?>(null) }
    LaunchedEffect(note) { if (note != null) lastNote = note }
    val shown = note ?: lastNote
    AnimatedVisibility(
        visible = note != null,
        enter = fadeIn() + slideInVertically { -it / 2 },
        exit = fadeOut() + slideOutVertically { -it / 2 },
        modifier = modifier,
    ) {
        if (shown != null) {
            val locale = LocalConfiguration.current.locales[0]
            val format = remember(locale) {
                DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, DATE_SKELETON), locale)
            }
            Box(
                modifier = Modifier
                    .width(SLIP_WIDTH)
                    .semantics { liveRegion = LiveRegionMode.Polite }
                    .clickable(
                        role = Role.Button,
                        onClickLabel = stringResource(R.string.habit_detail_resurfaced_open),
                        onClick = onOpen,
                    ),
            ) {
                val days = shown.daysAgo
                val ago = pluralStringResource(R.plurals.habit_detail_resurfaced_ago, days.toInt(), days)
                PaperSlip(
                    date = ago + DATE_SEPARATOR + shown.date.format(format),
                    note = shown.note,
                    ordinal = ordinal,
                    seed = shown.beadId.hashCode(),
                    tilt = SLIP_TILT,
                )
            }
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview
@Composable
internal fun ResurfacedNoteSlipPreview() {
    HabitTrackerTheme {
        ResurfacedNoteSlip(
            note = ResurfacedNote(
                beadId = "b1",
                date = LocalDate.of(2026, 10, 29),
                note = "Rainy, but I still went.",
                daysAgo = PREVIEW_DAYS_AGO,
            ),
            ordinal = PREVIEW_ORDINAL,
            onOpen = {},
        )
    }
}

private const val DATE_SKELETON = "MMMd"
private const val DATE_SEPARATOR = " · "
private const val SLIP_TILT = -3f
private const val PREVIEW_DAYS_AGO = 47L
private const val PREVIEW_ORDINAL = 12
private val SLIP_WIDTH: Dp = 232.dp
