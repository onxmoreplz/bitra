package com.habittracker.bitra.feature.archive

import com.habittracker.bitra.core.model.BeadStyle
import java.time.Instant
import java.time.ZoneId

/** 보관함 화면 (2026-12-17): 완성해 봉인한 병을 선반에 모아 보여 준다. */
data class ArchiveState(
    val isLoading: Boolean = true,
    /** 날짜를 보여 줄 시간대. */
    val zone: ZoneId = ZoneId.of("UTC"),
    /** 선반 한 줄(병 [JARS_PER_SHELF] 개)씩. 가장 최근에 채운 병이 맨 위 선반 왼쪽이다. */
    val shelves: List<ArchiveShelf> = emptyList(),
) {
    val jarCount: Int get() = shelves.sumOf { it.jars.size }
}

/** 선반 한 줄. [key] 는 목록이 줄을 알아보는 값이다. */
data class ArchiveShelf(val key: String, val jars: List<ArchivedJarUi>)

/** 봉인한 병 하나. [number] 는 그 습관에서 몇 번째로 채운 병인지(1부터)다. */
data class ArchivedJarUi(
    val habitId: String,
    val title: String,
    val beadStyle: BeadStyle,
    val capacity: Int,
    val number: Int,
    val firstAt: Instant,
    val lastAt: Instant,
    val noteCount: Int,
) {
    val key: String get() = "$habitId#$number"
}

/** 한 선반에 놓이는 병 수 (메인 화면 선반과 같다). */
internal const val JARS_PER_SHELF = 3

sealed interface ArchiveIntent {
    /** 선반의 병을 눌렀다: 그 병의 습관을 연다. */
    data class OpenJar(val habitId: String) : ArchiveIntent
}

sealed interface ArchiveSideEffect {
    data class NavigateToHabit(val habitId: String) : ArchiveSideEffect
}
