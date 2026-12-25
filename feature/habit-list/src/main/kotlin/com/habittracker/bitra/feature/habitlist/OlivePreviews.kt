package com.habittracker.bitra.feature.habitlist

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme

/** 성장 현황 (2026-12-26): 묘목 / 한가운데 / 다 자란 나무. */
@Preview
@Composable
internal fun OliveStatusPreview(hours: Int = STATUS_PREVIEW_HOURS) {
    HabitTrackerTheme { OliveStatusContent(activeHours = hours, onDismiss = {}) }
}

/** 성장 알림. [stage] 는 0부터다. */
@Preview
@Composable
internal fun OliveGrowthPreview(stage: Int = GROWTH_PREVIEW_STAGE) {
    HabitTrackerTheme { OliveGrowthContent(stage = stage, onOpenStatus = {}, onDismiss = {}) }
}

private const val STATUS_PREVIEW_HOURS = 338
private const val GROWTH_PREVIEW_STAGE = 7
