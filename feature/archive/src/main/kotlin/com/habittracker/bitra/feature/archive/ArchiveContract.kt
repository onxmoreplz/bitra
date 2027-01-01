package com.habittracker.bitra.feature.archive

import androidx.compose.runtime.Immutable
import com.habittracker.bitra.core.model.BeadColor
import com.habittracker.bitra.core.model.BeadDrop
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.DiaryHalf
import com.habittracker.bitra.core.model.DiaryVolume
import com.habittracker.bitra.core.model.EventBead
import java.time.Instant
import java.time.MonthDay
import java.time.ZoneId

/** 보관함 화면 (2026-12-17): 지난 다이어리(2026-12-25)와 완성해 봉인한 병을 모아 보여 준다. */
data class ArchiveState(
    val isLoading: Boolean = true,
    /** 날짜를 보여 줄 시간대. */
    val zone: ZoneId = ZoneId.of("UTC"),
    /** 글이 있는 지난 다이어리, 최근 권부터. 지금 쓰는 것은 메인 선반에 있어 빠진다. */
    val diaries: List<DiaryVolume> = emptyList(),
    /** 봉인한 병, 가장 최근에 채운 병부터. */
    val jars: List<ArchivedJarUi> = emptyList(),
    /** 골라 보는 습관. null 이면 모두 보인다. */
    val shownHabitId: String? = null,
    /** 크게 열어 메모를 읽고 있는 병 ([ArchivedJarUi.key]). */
    val openKey: String? = null,
    /** 기념일 구슬 장식장. 아직 읽지 못했으면 null. */
    val cabinet: BeadCabinet? = null,
) {
    /** 맨 아래에 선 장에 비치는 병: 병이 있는 습관마다 하나씩, 메인 화면의 장처럼 둘까지. */
    val cabinetJars: List<BeadStyle>
        get() = jars.distinctBy { it.habitId }.take(CABINET_JARS).map { it.beadStyle }

    /** 봉인한 병에 남긴 메모의 수. */
    val noteCount: Int get() = jars.sumOf { it.notes.size }

    val openJar: ArchivedJarUi? get() = openKey?.let { key -> jars.firstOrNull { it.key == key } }

    /** 병이 있는 습관들, 최근에 병을 채운 순. */
    val habits: List<JarHabit> get() = jars.distinctBy { it.habitId }.map { JarHabit(it.habitId, it.title) }

    /** 병이 많고 습관이 여럿일 때만 습관별로 골라 보게 한다. 몇 개뿐이면 한눈에 다 보인다. */
    val canChooseHabit: Boolean get() = jars.size > FEW_JARS && habits.size > 1

    /** 고른 습관의 병. 고른 습관이 없거나 병이 사라졌으면 모두. */
    val shownJars: List<ArchivedJarUi>
        get() = jars.filter { it.habitId == shownHabitId }.ifEmpty { jars }

    companion object {
        /** 이보다 많으면 습관별로 골라 볼 수 있다. */
        const val FEW_JARS = 9
        private const val CABINET_JARS = 2
    }
}

/** 병이 있는 습관 하나 (골라 보기의 이름). */
data class JarHabit(val id: String, val title: String)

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
    /** 이 병에 든 기념일 구슬의 자리와 모양. */
    val eventBeads: Map<Int, EventBead> = emptyMap(),
) {
    val key: String get() = "$habitId#$number"
}

/** 메모를 남긴 구슬 하나. [ordinal] 은 병에서 몇 번째 구슬인지(1부터)다. 메모 없는 구슬도 순서에는 센다. */
@Immutable
data class JarNote(val drop: BeadDrop, val ordinal: Int, val color: BeadColor)

sealed interface ArchiveIntent {
    /** 습관 이름을 눌러 그 습관의 병만 본다. null 이면 "모두". */
    data class ShowHabit(val habitId: String?) : ArchiveIntent

    /** 병을 눌렀다: 크게 열고 그 병에 남긴 메모를 보인다. */
    data class OpenJar(val key: String) : ArchiveIntent

    /** 크게 연 병에서 돌아간다. */
    data object CloseJar : ArchiveIntent

    /** 크게 연 병에서 "습관 열기" 를 눌렀다. */
    data class OpenHabit(val habitId: String) : ArchiveIntent

    /** 구슬 장식장을 눌러 가까이서 본다. */
    data object OpenBeadCabinet : ArchiveIntent

    data object CloseBeadCabinet : ArchiveIntent

    /** 장식장에서 앞이나 뒤의 해로 넘겼다. */
    data class ShowBeadYear(val year: Int) : ArchiveIntent

    /** 장식장의 칸을 눌렀다: 그 구슬의 이름과 날을 보인다. */
    data class ChooseBead(val bead: EventBead) : ArchiveIntent

    /** 생일을 적거나 고치려고 한다: 월·일을 고르는 시트를 연다. */
    data object AskBirthday : ArchiveIntent

    data object DismissBirthday : ArchiveIntent

    /** 생일을 정했다. null 이면 적어 둔 생일을 지운다. */
    data class SaveBirthday(val birthday: MonthDay?) : ArchiveIntent

    /** 지난 다이어리를 눌렀다: 그 권을 연다. */
    data class OpenDiary(val book: DiaryHalf) : ArchiveIntent
}

sealed interface ArchiveSideEffect {
    data class NavigateToHabit(val habitId: String) : ArchiveSideEffect

    data class NavigateToDiary(val book: DiaryHalf) : ArchiveSideEffect
}

/** 벽장의 한 층에 나란히 서는 병들. */
@Immutable
internal data class JarLine(val jars: List<ShelvedJar>)

/** 벽장에 놓인 병. [year] 는 채운 해가 둘 이상일 때 그 해의 첫 병에만 있고, 병 앞 선반에 새긴다. */
@Immutable
internal data class ShelvedJar(val jar: ArchivedJarUi, val year: Int?)

/** 돌에 꽂힌 다이어리, 오래된 권부터 (List 를 인자로 받으면 Compose 가 안정성을 못 안다). */
@Immutable
internal data class DiaryRow(val diaries: List<DiaryVolume>)
