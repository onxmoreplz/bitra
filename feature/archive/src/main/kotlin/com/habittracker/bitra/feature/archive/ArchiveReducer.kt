package com.habittracker.bitra.feature.archive

import com.habittracker.bitra.core.model.BeadDrop
import com.habittracker.bitra.core.model.DiaryVolume
import com.habittracker.bitra.core.model.Habit
import com.habittracker.bitra.core.model.JarProgress
import java.time.ZoneId

/** 저장소에서 온 데이터를 화면 상태로 바꾼다. ViewModel 없이 테스트한다 (MVI-03). */
internal object ArchiveReducer {

    fun reduce(habits: List<Habit>, dropsByHabit: Map<String, List<BeadDrop>>, zone: ZoneId): ArchiveState {
        val jars = habits
            .flatMap { habit -> sealedJarsOf(habit, dropsByHabit[habit.id].orEmpty()) }
            .sortedByDescending { it.lastAt }
        val shelves = jars.chunked(JARS_PER_SHELF).mapIndexed { index, row ->
            ArchiveShelf(key = row.first().key + "@" + index, jars = row)
        }
        return ArchiveState(isLoading = false, zone = zone, shelves = shelves)
    }

    /** 지금 쓰는 해([bookYear])보다 앞선 권만 보관함에 꽂는다. */
    fun withDiaries(state: ArchiveState, volumes: List<DiaryVolume>, bookYear: Int): ArchiveState =
        state.copy(diaries = volumes.filter { it.year < bookYear })

    /**
     * 습관의 구슬을 병 크기로 끊어, 봉인한 병만 돌려준다. 가득 찼지만 아직 봉인하지 않은 병은 상세 화면에서
     * "Seal the jar" 를 기다리는 중이라 보관함에 없다. 병 안 순서는 상세 화면과 같다 ([BeadDrop.JAR_ORDER]).
     */
    private fun sealedJarsOf(habit: Habit, drops: List<BeadDrop>): List<ArchivedJarUi> {
        val capacity = habit.jarSize.beads
        val ordered = drops.filter { it.isActive }.sortedWith(BeadDrop.JAR_ORDER)
        val progress = JarProgress(ordered.size, capacity)
        val awaitsSeal = progress.isJarJustFilled && !progress.isSealed(habit.sealedAtBeads)
        val sealedCount = progress.completedJars - if (awaitsSeal) 1 else 0
        return ordered.chunked(capacity).take(sealedCount).mapIndexed { index, jar ->
            ArchivedJarUi(
                habitId = habit.id,
                title = habit.title,
                beadStyle = habit.beadStyle,
                capacity = capacity,
                number = index + 1,
                firstAt = jar.minOf { it.droppedAt },
                lastAt = jar.maxOf { it.droppedAt },
                noteCount = jar.count { !it.note.isNullOrBlank() },
            )
        }
    }
}
