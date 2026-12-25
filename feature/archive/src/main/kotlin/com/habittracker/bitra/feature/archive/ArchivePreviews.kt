package com.habittracker.bitra.feature.archive

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.DiaryVolume
import java.time.Instant
import java.time.ZoneId

private val Zone: ZoneId = ZoneId.of("Asia/Seoul")

/** [period] 는 병을 채운 첫날과 마지막 날 (UTC 시각 글자). */
private fun jar(habitId: String, title: String, style: BeadStyle, number: Int, period: Pair<String, String>) =
    ArchivedJarUi(
        habitId = habitId,
        title = title,
        beadStyle = style,
        capacity = 100,
        number = number,
        firstAt = Instant.parse(period.first),
        lastAt = Instant.parse(period.second),
        noteCount = 4,
    )

private val Jars = listOf(
    jar("a", "아침 스트레칭", BeadStyle.WHITE, 2, "2026-10-02T00:00:00Z" to "2026-12-09T00:00:00Z"),
    jar("b", "독서", BeadStyle.WOOD, 1, "2026-09-01T00:00:00Z" to "2026-11-20T00:00:00Z"),
    jar("a", "아침 스트레칭", BeadStyle.WHITE, 1, "2026-06-01T00:00:00Z" to "2026-09-30T00:00:00Z"),
    jar("c", "물 마시기", BeadStyle.ALTERNATING, 1, "2026-05-01T00:00:00Z" to "2026-08-30T00:00:00Z"),
)

private fun stateOf(jars: List<ArchivedJarUi>) = ArchiveState(
    isLoading = false,
    zone = Zone,
    shelves = jars.chunked(JARS_PER_SHELF).mapIndexed { index, row -> ArchiveShelf("row-$index", row) },
)

/** 병이 네 개: 첫 줄은 가득, 둘째 줄은 하나. (병 그림은 물리 더미가 준비돼야 그려져 캡처에는 선반만 보인다) */
@Preview
@Composable
internal fun ArchivePreview() {
    HabitTrackerTheme { ArchiveScreen(state = stateOf(Jars), pile = null, onIntent = {}, onBack = {}) }
}

/** 네 해째: 지난 세 해의 다이어리가 맨 위 책꽂이에, 병은 그 아래. */
@Preview
@Composable
internal fun ArchiveDiariesPreview() {
    val diaries = listOf(
        DiaryVolume(year = 2028, entries = 301),
        DiaryVolume(year = 2027, entries = 1),
        DiaryVolume(year = 2026, entries = 214),
    )
    HabitTrackerTheme {
        ArchiveScreen(state = stateOf(Jars).copy(diaries = diaries), pile = null, onIntent = {}, onBack = {})
    }
}

/** 병이 하나뿐일 때. */
@Preview
@Composable
internal fun ArchiveSinglePreview() {
    HabitTrackerTheme { ArchiveScreen(state = stateOf(Jars.take(1)), pile = null, onIntent = {}, onBack = {}) }
}

/** 처음 쓰는 사람: 지난해 다이어리도 봉인한 병도 없다. */
@Preview
@Composable
internal fun ArchiveEmptyPreview() {
    HabitTrackerTheme { ArchiveScreen(state = stateOf(emptyList()), pile = null, onIntent = {}, onBack = {}) }
}

/** 열한 해째: 마련한 표지가 모두 꽂혀 한 줄을 넘긴다. */
@Preview
@Composable
internal fun ArchiveManyDiariesPreview() {
    val diaries = (2026..2036).map { DiaryVolume(year = it, entries = 200) }.reversed()
    HabitTrackerTheme {
        ArchiveScreen(state = stateOf(Jars).copy(diaries = diaries), pile = null, onIntent = {}, onBack = {})
    }
}
