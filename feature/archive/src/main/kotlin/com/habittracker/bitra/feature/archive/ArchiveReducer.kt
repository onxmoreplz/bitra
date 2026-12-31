package com.habittracker.bitra.feature.archive

import com.habittracker.bitra.core.model.BeadDrop
import com.habittracker.bitra.core.model.DiaryHalf
import com.habittracker.bitra.core.model.DiaryVolume
import com.habittracker.bitra.core.model.EventBead
import com.habittracker.bitra.core.model.EventBeads
import com.habittracker.bitra.core.model.Habit
import com.habittracker.bitra.core.model.JarMember
import com.habittracker.bitra.core.model.JarProgress
import com.habittracker.bitra.core.model.SharedJar
import java.time.LocalDate
import java.time.MonthDay
import java.time.ZoneId

/** 한 습관의 기록: 담은 구슬과, 함께 채우는 병이면 그 멤버. */
internal data class HabitBeads(
    val habit: Habit,
    val drops: List<BeadDrop>,
    val members: List<JarMember> = emptyList(),
)

/** 저장소에서 온 데이터를 화면 상태로 바꾼다. ViewModel 없이 테스트한다 (MVI-03). */
internal object ArchiveReducer {

    /** 지붕이 낮아 병을 세우지 않는 첫 층의 양 끝 칸. */
    private const val ROOF_ENDS = 2

    fun reduce(records: List<HabitBeads>, zone: ZoneId): ArchiveState = ArchiveState(
        isLoading = false,
        zone = zone,
        jars = records.flatMap { sealedJarsOf(it, zone) }.sortedByDescending { it.lastAt },
    )

    /** 지금 쓰는 권([current])보다 앞선 권만 보관함에 꽂는다. */
    fun withDiaries(state: ArchiveState, volumes: List<DiaryVolume>, current: DiaryHalf): ArchiveState =
        state.copy(diaries = volumes.filter { it.half < current })

    /** 받은 구슬이나 오늘이 바뀌었다. 보고 있던 해와 고른 칸은 그대로 둔다. */
    fun withEarnedBeads(
        state: ArchiveState,
        earnedDays: Set<LocalDate>,
        today: LocalDate,
        birthday: MonthDay?,
    ): ArchiveState {
        val cabinet = state.cabinet ?: BeadCabinet(year = BeadCabinet.currentYear(today), today = today)
        return state.copy(cabinet = cabinet.copy(today = today, earnedDays = earnedDays, birthday = birthday))
    }

    private fun reduceCabinet(cabinet: BeadCabinet, intent: ArchiveIntent): BeadCabinet = when (intent) {
        ArchiveIntent.OpenBeadCabinet -> cabinet.copy(isOpen = true)
        // 닫으면 고른 칸을 잊고 올해로 돌아온다
        ArchiveIntent.CloseBeadCabinet ->
            cabinet.copy(isOpen = false, chosen = null, year = BeadCabinet.currentYear(cabinet.today))
        is ArchiveIntent.ShowBeadYear -> cabinet.copy(year = intent.year, chosen = null)
        is ArchiveIntent.ChooseBead -> cabinet.copy(chosen = intent.bead.takeIf { it != cabinet.chosen })
        ArchiveIntent.AskBirthday -> cabinet.copy(isAskingBirthday = true)
        ArchiveIntent.DismissBirthday -> cabinet.copy(isAskingBirthday = false)
        // 정한 생일의 칸을 골라 두어 어디에 놓였는지 바로 보인다
        is ArchiveIntent.SaveBirthday -> cabinet.copy(
            isAskingBirthday = false,
            birthday = intent.birthday,
            chosen = EventBead.BIRTHDAY.takeIf { intent.birthday != null },
        )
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
        ArchiveIntent.AskBirthday,
        ArchiveIntent.DismissBirthday,
        is ArchiveIntent.SaveBirthday,
        -> state.copy(cabinet = state.cabinet?.let { reduceCabinet(it, intent) })
        is ArchiveIntent.OpenHabit, is ArchiveIntent.OpenDiary -> state
    }

    /**
     * 병을 책장의 층으로 나눈다. 둥근 지붕 아래의 첫 층은 양 끝이 낮아 [columns] 보다 둘 적게 선다.
     * 병이 적어도 지붕 아래와 그 밑의 한 층은 늘 있다.
     */
    fun lines(jars: List<ArchivedJarUi>, columns: Int, zone: ZoneId): List<JarLine> {
        val years = jars.map { it.lastAt.atZone(zone).year }
        val manyYears = years.distinct().size > 1
        val shelved = jars.mapIndexed { index, jar ->
            ShelvedJar(jar, year = years[index].takeIf { manyYears && years.getOrNull(index - 1) != it })
        }
        val underRoof = columns - ROOF_ENDS
        val below = shelved.drop(underRoof).chunked(columns).ifEmpty { listOf(emptyList()) }
        return (listOf(shelved.take(underRoof)) + below).map(::JarLine)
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
