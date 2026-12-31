package com.habittracker.bitra.feature.archive

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.habittracker.bitra.core.designsystem.component.rememberCloseUpLight
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.model.DayPart
import com.habittracker.bitra.core.model.DiaryHalf
import com.habittracker.bitra.core.model.DiaryVolume

@Composable
private fun Archive(state: ArchiveState, dayPart: DayPart? = null) {
    HabitTrackerTheme(night = dayPart == DayPart.NIGHT) {
        ArchiveScreen(state = state, onIntent = {}, onBack = {}, light = rememberCloseUpLight(dayPart))
    }
}

/** 첫해: 병 넷, 지난 다이어리는 아직 없다. */
@Preview
@Composable
internal fun ArchivePreview() = Archive(FourJars)

/** 네 해째: 지난 세 해의 다이어리가 맨 위 돌에. */
@Preview
@Composable
internal fun ArchiveDiariesPreview() = Archive(FourJars.copy(diaries = SampleDiaries))

/** 병이 하나뿐일 때. */
@Preview
@Composable
internal fun ArchiveSinglePreview() = Archive(FourJars.copy(jars = SampleJars.take(1)))

/** 처음 쓰는 사람: 지난 다이어리도 봉인한 병도 없다. */
@Preview
@Composable
internal fun ArchiveEmptyPreview() = Archive(FourJars.copy(jars = emptyList()))

/** 열한 해째: 마련한 표지가 모두 꽂힌다. */
@Preview
@Composable
internal fun ArchiveManyDiariesPreview() =
    Archive(FourJars.copy(diaries = (2026..2036).flatMap { year ->
        listOf(DiaryVolume(DiaryHalf(year, 1), entries = 90), DiaryVolume(DiaryHalf(year, 2), entries = 110))
    }.reversed()))

/** 세 해 넘게 쓴 사람: 병 마흔여덟 개. 작게 촘촘히 서고 해마다 나뉜다. */
@Preview
@Composable
internal fun ArchiveManyJarsPreview() = Archive(manyJars(MANY))

/** 그중 한 습관만 골라 볼 때. */
@Preview
@Composable
internal fun ArchiveOneHabitPreview() = Archive(manyJars(MANY).copy(shownHabitId = "b"))

/** 밤: 책과 병, 화병 곁에 등이 켜진다 (2026-12-28). */
@Preview
@Composable
internal fun ArchiveNightPreview() = Archive(FourJars.copy(diaries = SampleDiaries), DayPart.NIGHT)

/** 밤에 습관을 골라 볼 때: 고르는 글자와 병 이름이 모두 읽히는지 본다. */
@Preview
@Composable
internal fun ArchiveNightManyJarsPreview() = Archive(manyJars(MANY), DayPart.NIGHT)
