package com.habittracker.bitra.feature.archive

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.habittracker.bitra.core.designsystem.component.rememberCloseUpLight
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.model.DayPart

/** 병을 눌러 크게 열었을 때. */
@Preview
@Composable
internal fun JarPagePreview() = JarPreview(FourJars.copy(openKey = SampleJars[1].key))

/** 메모를 하나도 남기지 않은 작은 병. */
@Preview
@Composable
internal fun JarPageWithoutNotesPreview() = JarPreview(FourJars.copy(openKey = SampleJars[2].key))

@Composable
private fun JarPreview(state: ArchiveState, dayPart: DayPart? = null) {
    HabitTrackerTheme(night = dayPart == DayPart.NIGHT) {
        ArchiveScreen(state = state, onIntent = {}, onBack = {}, light = rememberCloseUpLight(dayPart))
    }
}

/** 밤에 연 병. */
@Preview
@Composable
internal fun JarPageNightPreview() = JarPreview(FourJars.copy(openKey = SampleJars[1].key), DayPart.NIGHT)
