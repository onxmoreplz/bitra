package com.habittracker.bitra.feature.habitdetail

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.habittracker.bitra.core.model.EventBead
import com.habittracker.bitra.core.model.EventDay
import java.time.LocalDate

/** 기념일 구슬을 처음 받아 크게 떠오른 순간 (2026-12-29). */
@Preview
@Composable
internal fun GainedBeadPreview() = Box {
    HabitDetailScreenPreview()
    GainedBead(
        gained = EventDay(LocalDate.of(2027, 12, 25), EventBead.ORNAMENT),
        count = 26,
        progress = { 1f },
        onIntent = {},
    )
}
