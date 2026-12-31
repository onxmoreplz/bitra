package com.habittracker.bitra.feature.archive

import com.habittracker.bitra.core.model.BeadDrop
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.DiaryHalf
import com.habittracker.bitra.core.model.DiaryVolume
import com.habittracker.bitra.core.model.EventBeads
import java.time.Instant
import java.time.LocalDate
import java.time.MonthDay
import java.time.ZoneId
import java.time.temporal.ChronoUnit

// 미리 보기와 캡처 테스트가 같이 쓰는 기록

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

internal val SampleJars = listOf(
    jar("a" to "아침 스트레칭", BeadStyle.WHITE, 100, "2026-10-02T00:00:00Z" to "2026-12-09T00:00:00Z", 4),
    jar("b" to "독서", BeadStyle.ALTERNATING, 100, "2026-09-01T00:00:00Z" to "2026-11-20T00:00:00Z", 4),
    jar("c" to "물 마시기", BeadStyle.WOOD, 30, "2026-05-01T00:00:00Z" to "2026-08-30T00:00:00Z", 0),
    jar("d" to "하루 한 번 하늘 보기", BeadStyle.WOOD, 14, "2026-04-02T00:00:00Z" to "2026-04-20T00:00:00Z", 1),
)

internal val SampleDiaries = listOf(
    DiaryVolume(DiaryHalf(2027, 1), entries = 151),
    DiaryVolume(DiaryHalf(2026, 2), entries = 1),
    DiaryVolume(DiaryHalf(2026, 1), entries = 114),
)

/** 8월 5일까지 몇 날만 빼고 모은 장식장. */
internal val SampleCabinet = BeadCabinet(
    year = 2027,
    today = LocalDate.of(2027, 8, 5),
    birthday = MonthDay.of(8, 20),
    earnedDays = EventBeads.calendar(2027)
        .map { it.date }
        .filterIndexed { index, date -> date.monthValue < 8 && index % MISSED_EVERY != 3 }
        .toSet(),
)
private const val MISSED_EVERY = 7

internal val FourJars = ArchiveState(isLoading = false, zone = Zone, jars = SampleJars, cabinet = SampleCabinet)

/** 세 해 동안 채운 병 [count] 개. 습관 넷을 돌려 가며 채웠다. */
internal fun manyJars(count: Int) = ArchiveState(
    isLoading = false,
    zone = Zone,
    cabinet = SampleCabinet,
    diaries = SampleDiaries,
    jars = List(count) { index ->
        val sample = SampleJars[index % SampleJars.size]
        val last = Instant.parse("2028-12-20T00:00:00Z").minus(index * DAYS_APART, ChronoUnit.DAYS)
        sample.copy(
            number = (count - 1 - index) / SampleJars.size + 1,
            firstAt = last.minus(DAYS_TO_FILL, ChronoUnit.DAYS),
            lastAt = last,
        )
    },
)

private const val DAYS_APART = 20L
private const val DAYS_TO_FILL = 34L
internal const val MANY = 48
