package com.habittracker.bitra.feature.habitlist

import com.habittracker.bitra.core.designsystem.component.BOWL_BEADS
import com.habittracker.bitra.core.designsystem.component.CABINET_BOOKS
import com.habittracker.bitra.core.model.BeadDrop
import com.habittracker.bitra.core.model.DiaryHalf
import com.habittracker.bitra.core.model.DiaryVolume
import com.habittracker.bitra.core.model.EventBead
import com.habittracker.bitra.core.model.EventBeads
import com.habittracker.bitra.core.model.Habit
import com.habittracker.bitra.core.model.JarMember
import com.habittracker.bitra.core.model.JarProgress
import com.habittracker.bitra.core.model.SharedJar
import com.habittracker.bitra.core.model.nameWithoutId
import com.habittracker.bitra.core.model.latestEventBeads
import java.time.LocalDate
import kotlin.math.ceil

/** 저장소에서 온 데이터를 화면 상태로 바꾼다. ViewModel 없이 테스트한다 (MVI-03). */
internal object HabitListReducer {

    fun reduce(
        state: HabitListState,
        habits: List<Habit>,
        beadCounts: Map<String, Int>,
        todayCounts: Map<String, Int> = emptyMap(),
        today: LocalDate? = state.today,
    ): HabitListState =
        state.copy(
            isLoading = false,
            today = today,
            habits = habits.map { habit ->
                val progress = JarProgress(beadCounts[habit.id] ?: 0, habit.jarSize.beads)
                // 가득 찼지만 아직 봉인하지 않은 병은 선반(보관함)에 올라가기 전이다
                val awaitsSeal = progress.isJarJustFilled && !progress.isSealed(habit.sealedAtBeads)
                HabitCardUi(
                    id = habit.id,
                    title = habit.title,
                    subtitle = habit.subtitle,
                    beadStyle = habit.beadStyle,
                    beadsInCurrentJar = progress.beadsInCurrentJar,
                    jarCapacity = habit.jarSize.beads,
                    completedJars = progress.completedJars,
                    sealedJars = progress.completedJars - if (awaitsSeal) 1 else 0,
                    todayBeads = todayCounts[habit.id] ?: 0,
                )
            },
        )

    /** 올리브 알림·현황 창의 상태 전이. 현황 창을 열면 알림을 눌러 왔어도 알림은 거둔다. 올리브와 무관한 Intent 는 그대로 둔다. */
    fun reduceOlive(state: HabitListState, intent: HabitListIntent): HabitListState = when (intent) {
        HabitListIntent.OpenOliveStatus -> state.copy(oliveStatusOpen = true, oliveGrewTo = null)
        HabitListIntent.DismissOliveStatus -> state.copy(oliveStatusOpen = false)
        HabitListIntent.DismissOliveGrowthNotice -> state.copy(oliveGrewTo = null)
        else -> state
    }

    /**
     * 선반의 다이어리와 보관함에 꽂힌 지난 권. [seen] 은 새 권 안내를 마지막으로 읽은 권이라, 지금 것을 아직 읽지 않았고
     * 바로 앞 반기에 쓴 글이 있을 때만 안내한다.
     */
    fun withDiaries(
        state: HabitListState,
        book: DiaryHalf,
        volumes: List<DiaryVolume>,
        seen: DiaryHalf?,
    ): HabitListState {
        val shelved = volumes.filter { it.half < book }
        return state.copy(
            book = book,
            shelvedDiaries = shelved.size,
            cabinet = state.cabinet.copy(books = shelved.map { it.half }.sorted().takeLast(CABINET_BOOKS)),
            justShelved = shelved.firstOrNull { it.half == book.previous() && seen != book },
        )
    }

    /** 지금 병에 든 기념일 구슬을 카드에 붙인다 (습관 id → [EventBeads.fromLast]). */
    fun withEventBeads(state: HabitListState, fromLast: Map<String, Map<Int, EventBead>>): HabitListState = state.copy(
        habits = state.habits.map { card ->
            card.copy(eventBeads = EventBeads.placesInJar(fromLast[card.id].orEmpty(), card.beadsInCurrentJar))
        },
    )

    /** 오늘이 기념일이면 그날의 구슬을 하루 내내 선반에 놓아 둔다. 받은 구슬은 최근 것부터 보관함의 그릇에 얹는다. */
    fun withEarnedDays(state: HabitListState, earnedDays: Set<LocalDate>, today: LocalDate): HabitListState =
        state.copy(
            todayEvent = EventBeads.on(today),
            todayEventEarned = today in earnedDays,
            cabinet = state.cabinet.copy(beads = earnedDays.latestEventBeads(BOWL_BEADS)),
        )

    /** 함께 채우는 병마다 몫을 카드에 붙인다 (습관 id → [sharedCardOf]). 없는 카드는 개인 병이다. */
    fun withSharedCards(state: HabitListState, cards: Map<String, SharedCardUi>): HabitListState =
        state.copy(habits = state.habits.map { it.copy(shared = cards[it.id]) })

    /**
     * 함께 채우는 병 카드의 두 색 비율과 몫. 상세 화면처럼 병 순서로 지금 병([JarProgress.beadsInCurrentJar])만 센다.
     * 몫은 나부터, 지금 함께하는 사람과 지금 병에 구슬이 남아 있는 사람만 (떠난 사람의 구슬도 병에 남는다).
     */
    fun sharedCardOf(habit: Habit, drops: List<BeadDrop>, members: List<JarMember>, myUid: String?): SharedCardUi {
        val active = drops.filter { it.isActive }.sortedWith(BeadDrop.JAR_ORDER)
        val inJar = JarProgress(active.size, habit.jarSize.beads).beadsInCurrentJar
        val perMember = SharedJar.beadsPerMember(active.takeLast(inJar), members)
        val counts = members.sortedBy { it.uid != myUid }
            .filter { it.isActive || (perMember[it.uid] ?: 0) > 0 }
            .map { MemberBeads(it.color, perMember[it.uid] ?: 0, nameWithoutId(it.displayName)) }
        val partner = members.firstOrNull { it.uid != myUid && it.isActive }
        return SharedCardUi(
            woodShare = SharedJar.woodShare(active, members, habit.beadStyle.colorAt(0), inJar),
            counts = counts,
            partnerName = partner?.displayName?.let(::nameWithoutId)?.takeIf(String::isNotEmpty),
        )
    }

    /** 흐르는 모래시계에 [left] 만큼 남았을 때의 그림 (4분의 몇). 조금이라도 남았으면 1 이다. */
    fun sandQuarters(left: Float): Int = ceil(left.coerceIn(0f, 1f) * QUARTERS).toInt()

    private const val QUARTERS = 4
}
