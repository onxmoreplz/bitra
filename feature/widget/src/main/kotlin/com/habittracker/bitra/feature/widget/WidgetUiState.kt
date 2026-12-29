package com.habittracker.bitra.feature.widget

import com.habittracker.bitra.core.domain.BeadDropRule
import com.habittracker.bitra.core.domain.DropBlock
import com.habittracker.bitra.core.model.BeadDrop
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.EventBead
import com.habittracker.bitra.core.model.EventBeads
import com.habittracker.bitra.core.model.Habit
import com.habittracker.bitra.core.model.JarMember
import com.habittracker.bitra.core.model.JarProgress
import com.habittracker.bitra.core.model.SharedJar
import java.time.LocalDate
import java.time.ZoneId

/** 위젯 하나가 그리는 내용. 저장소 값에서 [of] 로 만든다 (순수 함수라 JVM 테스트로 확인한다). */
internal sealed interface WidgetUiState {

    /** 고른 습관이 없거나 지워졌다. 누르면 앱을 연다. */
    data object NoHabit : WidgetUiState

    data class Jar(
        val habitId: String,
        val title: String,
        val beadStyle: BeadStyle,
        val beadsInJar: Int,
        val capacity: Int,
        val todayBeads: Int,
        val dailyLimit: Int,
        /** 지금 담을 수 없는 이유. null이면 담을 수 있다. */
        val block: DropBlock?,
        /** 이 위젯에서 방금 담은 구슬이 아직 마지막 구슬이다: "구슬을 담았어요 · 되돌리기" 를 보여준다. */
        val justAdded: Boolean,
        /** 함께 채우는 병: 지금 병의 원목색 비율. 개인 병이나 빈 병은 null. */
        val woodShare: Float? = null,
        /** 지금 병에 든 기념일 구슬의 자리와 모양. */
        val eventBeads: Map<Int, EventBead> = emptyMap(),
    ) : WidgetUiState

    companion object {
        /**
         * [drops] 는 그 습관의 활성 구슬. [lastDropId] 는 이 위젯이 마지막으로 담은 구슬 id.
         * 위젯은 병을 봉인할 수 없으므로, 꽉 찬 병은 앱에서 봉인할 때까지 담기를 막는다.
         * 앱에서 봉인하면 [Habit.sealedAtBeads] 가 저장되어 위젯도 새 빈 병으로 이어 간다.
         */
        fun of(
            habit: Habit?,
            drops: List<BeadDrop>,
            today: LocalDate,
            zone: ZoneId,
            lastDropId: String?,
        ): WidgetUiState {
            if (habit == null || !habit.isActive) return NoHabit
            val active = drops.filter { it.isActive && it.habitId == habit.id }
            val capacity = habit.jarSize.beads
            val todayBeads = BeadDropRule.countOn(active, today, zone)
            val progress = JarProgress(active.size, capacity)
            val latest = active.maxWithOrNull(compareBy<BeadDrop> { it.droppedAt }.thenBy { it.id })
            val inJar = progress.beadsInJar(habit.sealedAtBeads)
            val events = EventBeads.among(active.sortedWith(BeadDrop.JAR_ORDER), zone)
            return Jar(
                habitId = habit.id,
                title = habit.title,
                beadStyle = habit.beadStyle,
                beadsInJar = inJar,
                capacity = capacity,
                todayBeads = todayBeads,
                dailyLimit = habit.dailyLimit,
                block = BeadDropRule.blockReason(
                    totalBeads = active.size,
                    todayBeads = todayBeads,
                    capacity = capacity,
                    dailyLimit = habit.dailyLimit,
                    fullAcknowledged = progress.isSealed(habit.sealedAtBeads),
                ),
                justAdded = lastDropId != null && latest?.id == lastDropId &&
                    latest.droppedAt.atZone(zone).toLocalDate() == today,
                eventBeads = EventBeads.inJar(events, first = active.size - inJar, count = inJar),
            )
        }

        /** 구독이 끝나 잠긴 습관이면 담기를 막는다. 병과 숫자는 그대로 보인다. */
        fun withLock(state: WidgetUiState, locked: Boolean): WidgetUiState =
            if (state is Jar && locked) state.copy(block = DropBlock.LOCKED) else state

        /** 함께 채우는 병이면 멤버의 색으로 두 색 비율을 붙인다. 개인 병·빈 병은 그대로 둔다. */
        fun withSharedColors(
            state: WidgetUiState,
            habit: Habit?,
            drops: List<BeadDrop>,
            members: List<JarMember>,
        ): WidgetUiState =
            if (state is Jar && habit?.isShared == true) {
                val fallback = habit.beadStyle.colorAt(0)
                state.copy(woodShare = SharedJar.woodShare(drops, members, fallback, state.beadsInJar))
            } else {
                state
            }
    }
}
