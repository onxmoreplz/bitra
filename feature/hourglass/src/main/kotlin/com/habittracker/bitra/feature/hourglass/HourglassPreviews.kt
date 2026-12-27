package com.habittracker.bitra.feature.hourglass

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.habittracker.bitra.core.designsystem.component.rememberCloseUpLight
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.model.DayPart
import com.habittracker.bitra.core.model.HourglassRun
import java.time.Duration
import java.time.Instant
import java.time.LocalTime

private val PreviewStart = Instant.parse("2026-12-27T00:53:00Z")
private val PreviewLeft = Duration.ofSeconds(984)
private val PreviewHours = HourglassHours(LocalTime.of(9, 53), LocalTime.of(10, 18))

@Composable
private fun PreviewScreen(
    state: HourglassState,
    dayPart: DayPart? = null,
) = HabitTrackerTheme(night = dayPart == DayPart.NIGHT) {
    HourglassScreen(
        state = state,
        onIntent = {},
        onBack = {},
        light = rememberCloseUpLight(dayPart),
        loadedAtOnce = true,
    )
}

@Preview
@Composable
internal fun HourglassSettingPreview() = PreviewScreen(HourglassState())

@Preview
@Composable
internal fun HourglassOneMinutePreview() = PreviewScreen(HourglassState(minutes = HourglassRun.MIN_MINUTES))

@Preview
@Composable
internal fun HourglassFullPreview() = PreviewScreen(HourglassState(minutes = HourglassRun.MAX_MINUTES))

@Preview
@Composable
internal fun HourglassRunningPreview() = PreviewScreen(
    HourglassState(
        phase = HourglassPhase.Running,
        turnedAt = PreviewStart,
        left = PreviewLeft,
    ),
)

@Preview
@Composable
internal fun HourglassDonePreview() = PreviewScreen(
    HourglassState(
        phase = HourglassPhase.Done,
        turnedAt = PreviewStart,
        hours = PreviewHours,
    ),
)

/** 밤: 유리 뒤에 등 하나 (2026-12-28). */
@Preview
@Composable
internal fun HourglassNightPreview() = PreviewScreen(HourglassState(), DayPart.NIGHT)

@Preview
@Composable
internal fun HourglassNightRunningPreview() = PreviewScreen(
    HourglassState(phase = HourglassPhase.Running, turnedAt = PreviewStart, left = PreviewLeft),
    DayPart.NIGHT,
)
