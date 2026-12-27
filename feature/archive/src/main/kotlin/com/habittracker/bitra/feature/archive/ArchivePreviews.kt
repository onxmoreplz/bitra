package com.habittracker.bitra.feature.archive

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.model.DiaryVolume

@Composable
private fun Archive(state: ArchiveState) {
    HabitTrackerTheme { ArchiveScreen(state = state, onIntent = {}, onBack = {}) }
}

/** 첫해: 병 넷, 지난해 다이어리는 아직 없다. */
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

/** 처음 쓰는 사람: 지난해 다이어리도 봉인한 병도 없다. */
@Preview
@Composable
internal fun ArchiveEmptyPreview() = Archive(FourJars.copy(jars = emptyList()))

/** 열한 해째: 마련한 표지가 모두 꽂힌다. */
@Preview
@Composable
internal fun ArchiveManyDiariesPreview() =
    Archive(FourJars.copy(diaries = (2026..2036).map { DiaryVolume(year = it, entries = 200) }.reversed()))

/** 세 해 넘게 쓴 사람: 병 마흔여덟 개. 작게 촘촘히 서고 해마다 나뉜다. */
@Preview
@Composable
internal fun ArchiveManyJarsPreview() = Archive(manyJars(MANY))

/** 그중 한 습관만 골라 볼 때. */
@Preview
@Composable
internal fun ArchiveOneHabitPreview() = Archive(manyJars(MANY).copy(shownHabitId = "b"))
