package com.habittracker.bitra.feature.archive

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.model.BeadDrop
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.DiaryVolume
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

private val Zone: ZoneId = ZoneId.of("Asia/Seoul")

/** 메모는 이만큼마다 한 알씩 남긴 것으로 친다. */
private const val NOTE_EVERY = 23

private val NoteTexts = listOf(
    "지하철에서 스무 장 읽었다",
    "비가 왔지만 그래도 했다",
    "계속 건너뛰던 장을 드디어 끝냈다. 별것 아니었는데 왜 그렇게 미뤘을까",
    "깜빡할 뻔했다",
)

private fun notes(habitId: String, style: BeadStyle, first: Instant, count: Int) = List(count) { index ->
    val inJar = index * NOTE_EVERY
    val at = first.plus(inJar.toLong(), ChronoUnit.DAYS)
    JarNote(
        drop = BeadDrop("$habitId-$inJar", habitId, at, note = NoteTexts[index % NoteTexts.size]),
        ordinal = inJar + 1,
        color = style.colorAt(inJar),
    )
}

/** [period] 는 병을 채운 첫날과 마지막 날 (UTC 시각 글자). */
private fun jar(
    name: Pair<String, String>,
    style: BeadStyle,
    capacity: Int,
    period: Pair<String, String>,
    noteCount: Int,
): ArchivedJarUi {
    val first = Instant.parse(period.first)
    return ArchivedJarUi(
        habitId = name.first,
        title = name.second,
        beadStyle = style,
        capacity = capacity,
        number = 1,
        firstAt = first,
        lastAt = Instant.parse(period.second),
        notes = notes(name.first, style, first, noteCount),
    )
}

private val Jars = listOf(
    jar("a" to "아침 스트레칭", BeadStyle.WHITE, 100, "2026-10-02T00:00:00Z" to "2026-12-09T00:00:00Z", 4),
    jar("b" to "독서", BeadStyle.ALTERNATING, 100, "2026-09-01T00:00:00Z" to "2026-11-20T00:00:00Z", 4),
    jar("c" to "물 마시기", BeadStyle.WOOD, 30, "2026-05-01T00:00:00Z" to "2026-08-30T00:00:00Z", 0),
    jar("d" to "하루 한 번 하늘 보기", BeadStyle.WOOD, 14, "2026-04-02T00:00:00Z" to "2026-04-20T00:00:00Z", 1),
)

private val Diaries = listOf(
    DiaryVolume(year = 2028, entries = 301),
    DiaryVolume(year = 2027, entries = 1),
    DiaryVolume(year = 2026, entries = 214),
)

private val FourJars = ArchiveState(isLoading = false, zone = Zone, jars = Jars)

@Composable
private fun Archive(state: ArchiveState) {
    HabitTrackerTheme { ArchiveScreen(state = state, onIntent = {}, onBack = {}) }
}

/** 첫해: 병 넷, 지난해 다이어리는 아직 없다. */
@Preview
@Composable
internal fun ArchivePreview() = Archive(FourJars)

/** 네 해째: 지난 세 해의 다이어리가 맨 위 돌에, 병은 그 아래. */
@Preview
@Composable
internal fun ArchiveDiariesPreview() = Archive(FourJars.copy(diaries = Diaries))

/** 병이 하나뿐일 때. */
@Preview
@Composable
internal fun ArchiveSinglePreview() = Archive(FourJars.copy(jars = Jars.take(1)))

/** 처음 쓰는 사람: 지난해 다이어리도 봉인한 병도 없다. */
@Preview
@Composable
internal fun ArchiveEmptyPreview() = Archive(FourJars.copy(jars = emptyList()))

/** 열한 해째: 마련한 표지가 모두 꽂힌다. */
@Preview
@Composable
internal fun ArchiveManyDiariesPreview() =
    Archive(FourJars.copy(diaries = (2026..2036).map { DiaryVolume(year = it, entries = 200) }.reversed()))

/** 병을 눌러 크게 열었을 때. */
@Preview
@Composable
internal fun JarPagePreview() = Archive(FourJars.copy(openKey = Jars[1].key))

/** 메모를 하나도 남기지 않은 작은 병. */
@Preview
@Composable
internal fun JarPageWithoutNotesPreview() = Archive(FourJars.copy(openKey = Jars[2].key))
