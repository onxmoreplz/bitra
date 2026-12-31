package com.habittracker.bitra.feature.archive

import com.habittracker.bitra.core.model.BeadDrop
import com.habittracker.bitra.core.model.DiaryHalf
import com.habittracker.bitra.core.model.DiaryVolume
import com.habittracker.bitra.core.model.EventBeads
import com.habittracker.bitra.core.model.Habit
import com.habittracker.bitra.core.model.JarMember
import com.habittracker.bitra.core.model.JarProgress
import com.habittracker.bitra.core.model.SharedJar
import java.time.LocalDate
import java.time.ZoneId

/** 한 습관의 기록: 담은 구슬과, 함께 채우는 병이면 그 멤버. */
internal data class HabitBeads(
    val habit: Habit,
    val drops: List<BeadDrop>,
    val members: List<JarMember> = emptyList(),
)

/** 저장소에서 온 데이터를 화면 상태로 바꾼다. ViewModel 없이 테스트한다 (MVI-03). */
internal object ArchiveReducer {

    fun reduce(records: List<HabitBeads>, zone: ZoneId): ArchiveState = ArchiveState(
        isLoading = false,
        zone = zone,
        jars = records.flatMap { sealedJarsOf(it, zone) }.sortedByDescending { it.lastAt },
    )

    /** 지금 쓰는 권([current])보다 앞선 권만 보관함에 꽂는다. */
    fun withDiaries(state: ArchiveState, volumes: List<DiaryVolume>, current: DiaryHalf): ArchiveState =
        state.copy(diaries = volumes.filter { it.half < current })

    /** 받은 구슬이나 오늘이 바뀌었다. 보고 있던 해와 고른 칸은 그대로 둔다. */
    fun withEarnedBeads(state: ArchiveState, earnedDays: Set<LocalDate>, today: LocalDate): ArchiveState {
        val cabinet = state.cabinet ?: BeadCabinet(year = BeadCabinet.currentYear(today), today = today)
        return state.copy(cabinet = cabinet.copy(today = today, earnedDays = earnedDays))
    }

    private fun reduceCabinet(cabinet: BeadCabinet, intent: ArchiveIntent): BeadCabinet = when (intent) {
        ArchiveIntent.OpenBeadCabinet -> cabinet.copy(isOpen = true)
        // 닫으면 고른 칸을 잊고 올해로 돌아온다
        ArchiveIntent.CloseBeadCabinet ->
            cabinet.copy(isOpen = false, chosen = null, year = BeadCabinet.currentYear(cabinet.today))
        is ArchiveIntent.ShowBeadYear -> cabinet.copy(year = intent.year, chosen = null)
        is ArchiveIntent.ChooseBead -> cabinet.copy(chosen = intent.date.takeIf { it != cabinet.chosen })
        else -> cabinet
    }

    /** 병을 크게 열거나 닫고, 볼 습관을 고른다. 화면 밖으로 나가는 일은 상태를 바꾸지 않는다. */
    fun reduce(state: ArchiveState, intent: ArchiveIntent): ArchiveState = when (intent) {
        is ArchiveIntent.OpenJar ->
            if (state.jars.any { it.key == intent.key }) state.copy(openKey = intent.key) else state
        ArchiveIntent.CloseJar -> state.copy(openKey = null)
        is ArchiveIntent.ShowHabit -> state.copy(shownHabitId = intent.habitId)
        ArchiveIntent.OpenBeadCabinet,
        ArchiveIntent.CloseBeadCabinet,
        is ArchiveIntent.ShowBeadYear,
        is ArchiveIntent.ChooseBead,
        -> state.copy(cabinet = state.cabinet?.let { reduceCabinet(it, intent) })
        is ArchiveIntent.OpenHabit, is ArchiveIntent.OpenDiary -> state
    }

    /** 병을 [columns] 개씩 줄로 나눈다. 채운 해가 둘 이상이면 해마다 새 줄에서 시작하고 첫 줄에 해를 적는다. */
    fun lines(jars: List<ArchivedJarUi>, columns: Int, zone: ZoneId): List<JarLine> {
        val byYear = jars.groupBy { it.lastAt.atZone(zone).year }
        return byYear.flatMap { (year, ofYear) ->
            ofYear.chunked(columns).mapIndexed { index, row ->
                JarLine(year = year.takeIf { index == 0 && byYear.size > 1 }, jars = row)
            }
        }
    }

    /**
     * 습관의 구슬을 병 크기로 끊어, 봉인한 병만 돌려준다. 가득 찼지만 아직 봉인하지 않은 병은 상세 화면에서
     * "Seal the jar" 를 기다리는 중이라 보관함에 없다. 병 안 순서는 상세 화면과 같다 ([BeadDrop.JAR_ORDER]).
     */
    private fun sealedJarsOf(record: HabitBeads, zone: ZoneId): List<ArchivedJarUi> {
        val habit = record.habit
        val capacity = habit.jarSize.beads
        val ordered = record.drops.filter { it.isActive }.sortedWith(BeadDrop.JAR_ORDER)
        val events = EventBeads.among(ordered, zone)
        val progress = JarProgress(ordered.size, capacity)
        val awaitsSeal = progress.isJarJustFilled && !progress.isSealed(habit.sealedAtBeads)
        val sealedCount = progress.completedJars - if (awaitsSeal) 1 else 0
        return ordered.chunked(capacity).take(sealedCount).mapIndexed { index, jar ->
            val owned = if (habit.isShared) {
                SharedJar.beadColors(jar, record.members, fallback = habit.beadStyle.colorAt(0))
            } else {
                null
            }
            ArchivedJarUi(
                habitId = habit.id,
                title = habit.title,
                beadStyle = habit.beadStyle,
                capacity = capacity,
                number = index + 1,
                firstAt = jar.minOf { it.droppedAt },
                lastAt = jar.maxOf { it.droppedAt },
                notes = jar.withIndex().filter { !it.value.note.isNullOrBlank() }.map { (inJar, drop) ->
                    JarNote(drop, ordinal = inJar + 1, color = owned?.get(inJar) ?: habit.beadStyle.colorAt(inJar))
                },
                beadColors = owned,
                eventBeads = EventBeads.inJar(events, first = index * capacity, count = capacity),
            )
        }
    }
}
