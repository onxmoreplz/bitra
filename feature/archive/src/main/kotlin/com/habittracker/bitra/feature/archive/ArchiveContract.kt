package com.habittracker.bitra.feature.archive

import androidx.compose.runtime.Immutable
import com.habittracker.bitra.core.model.BeadColor
import com.habittracker.bitra.core.model.BeadDrop
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.DiaryVolume
import java.time.Instant
import java.time.ZoneId

/** 보관함 화면 (2026-12-17): 완성해 봉인한 병과 지난해 다이어리(2026-12-25)를 흰 벽의 돌 위에 놓아 보여 준다. */
data class ArchiveState(
    val isLoading: Boolean = true,
    /** 날짜를 보여 줄 시간대. */
    val zone: ZoneId = ZoneId.of("UTC"),
    /** 글이 있는 지난해 다이어리, 최근 해부터. 지금 쓰는 올해 것은 메인 선반에 있어 빠진다. */
    val diaries: List<DiaryVolume> = emptyList(),
    /** 봉인한 병, 가장 최근에 채운 병부터. */
    val jars: List<ArchivedJarUi> = emptyList(),
    /** 크게 열어 메모를 읽고 있는 병 ([ArchivedJarUi.key]). */
    val openKey: String? = null,
) {
    /** 봉인한 병에 남긴 메모의 수. */
    val noteCount: Int get() = jars.sumOf { it.notes.size }

    val openJar: ArchivedJarUi? get() = openKey?.let { key -> jars.firstOrNull { it.key == key } }

    /** 여러 해에 걸쳐 채웠으면 병마다 해도 적는다. */
    val spansYears: Boolean
        get() = jars.flatMap { listOf(it.firstAt, it.lastAt) }.distinctBy { it.atZone(zone).year }.size > 1
}

/** 봉인한 병 하나. [number] 는 그 습관에서 몇 번째로 채운 병인지(1부터)다. */
data class ArchivedJarUi(
    val habitId: String,
    val title: String,
    val beadStyle: BeadStyle,
    val capacity: Int,
    val number: Int,
    val firstAt: Instant,
    val lastAt: Instant,
    /** 이 병의 구슬에 남긴 메모, 담은 순서. */
    val notes: List<JarNote> = emptyList(),
    /** 함께 채운 병이면 구슬 주인의 색, 개인 병이면 null ([beadStyle] 로 정해진다). */
    val beadColors: List<BeadColor>? = null,
) {
    val key: String get() = "$habitId#$number"
}

/** 메모를 남긴 구슬 하나. [ordinal] 은 병에서 몇 번째 구슬인지(1부터)다. 메모 없는 구슬도 순서에는 센다. */
@Immutable
data class JarNote(val drop: BeadDrop, val ordinal: Int, val color: BeadColor)

sealed interface ArchiveIntent {
    /** 돌 위의 병을 눌렀다: 크게 열고 그 병에 남긴 메모를 보인다. */
    data class OpenJar(val key: String) : ArchiveIntent

    /** 크게 연 병에서 돌아간다. */
    data object CloseJar : ArchiveIntent

    /** 크게 연 병에서 "습관 열기" 를 눌렀다. */
    data class OpenHabit(val habitId: String) : ArchiveIntent

    /** 지난해 다이어리를 눌렀다: 그해 다이어리를 연다. */
    data class OpenDiary(val year: Int) : ArchiveIntent
}

sealed interface ArchiveSideEffect {
    data class NavigateToHabit(val habitId: String) : ArchiveSideEffect

    data class NavigateToDiary(val year: Int) : ArchiveSideEffect
}

/** 넓은 화면에서 양쪽 벽에 나란히 서는 병 둘 (마지막은 하나일 수 있다). */
@Immutable
internal data class JarPair(val jars: List<ArchivedJarUi>)

/** 돌 하나에 꽂히는 다이어리 (List 를 인자로 받으면 Compose 가 안정성을 못 안다). */
@Immutable
internal data class DiaryRow(val diaries: List<DiaryVolume>)
