package com.habittracker.bitra.feature.diary

import com.habittracker.bitra.core.model.DiaryEntry
import com.habittracker.bitra.core.model.DiaryGoals
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

internal object DiaryListReducer {
    /** 글을 읽었다. 처음이면 [openingDay] 를 골라 둔다. */
    fun withEntries(
        state: DiaryListState,
        today: LocalDate,
        time: LocalTime,
        entries: List<DiaryEntry>,
    ): DiaryListState {
        val selected = state.selected ?: openingDay(today, time, entries)
        return state.copy(
            isLoading = false,
            today = today,
            entries = entries,
            month = state.month ?: YearMonth.from(selected),
            selected = selected,
        )
    }

    /** 화면으로 돌아왔다. 날이 바뀌었으면 고른 날을 새로 정하고, 같은 날이면 보던 그대로 둔다. */
    fun returned(state: DiaryListState, today: LocalDate, time: LocalTime): DiaryListState =
        if (state.today == null || state.today == today) {
            state
        } else {
            withEntries(state.copy(month = null, selected = null), today, time, state.entries)
        }

    /**
     * 처음에 골라 둘 날. 보통은 오늘이지만, 자정을 넘긴 새벽([NIGHT_ENDS] 전)에 어제 글이 아직 없으면 어제다.
     * 잠들기 전에 쓰는 사람에게 그 시각의 "오늘"은 아직 어제이기 때문이다.
     */
    private fun openingDay(today: LocalDate, time: LocalTime, entries: List<DiaryEntry>): LocalDate {
        val yesterday = today.minusDays(1)
        val stillLastNight = time < NIGHT_ENDS && DiaryEntry.canEdit(yesterday, today)
        return if (stillLastNight && entries.none { it.date == yesterday }) yesterday else today
    }

    fun withGoals(state: DiaryListState, goals: DiaryGoals): DiaryListState = state.copy(goals = goals)

    fun reduce(state: DiaryListState, intent: DiaryListIntent): DiaryListState = when (intent) {
        DiaryListIntent.PreviousMonth -> if (state.canGoPrevious) state.shiftMonth(-1) else state
        DiaryListIntent.NextMonth -> if (state.canGoNext) state.shiftMonth(1) else state
        // 오지 않은 날은 고르지 않는다
        is DiaryListIntent.SelectDate ->
            if (state.today != null && intent.date > state.today) state else state.copy(selected = intent.date)
        DiaryListIntent.EditGoal -> startGoalEdit(state)
        is DiaryListIntent.ChangeGoalText ->
            state.copy(goalEdit = state.goalEdit?.copy(text = intent.text.take(DiaryGoals.MAX_LENGTH)))
        // 저장은 ViewModel 이 저장소에 쓴 뒤 부른다. 상태로는 창만 닫는다
        DiaryListIntent.SaveGoal, DiaryListIntent.DismissGoalEdit -> state.copy(goalEdit = null)
        DiaryListIntent.OpenSelected, DiaryListIntent.OpenFeed, DiaryListIntent.Return -> state
    }

    private fun startGoalEdit(state: DiaryListState): DiaryListState {
        val month = state.month ?: return state
        return state.copy(goalEdit = GoalEdit(month, state.goals.monthGoal(month)))
    }

    /** 넘긴 달에 고른 날이 없으면 그 달의 첫 글(없으면 1일)로 고른 날을 옮겨, 아래 글이 보이는 달과 어긋나지 않게 한다. */
    private fun DiaryListState.shiftMonth(delta: Long): DiaryListState {
        val next = (month ?: return this).plusMonths(delta)
        val inMonth = entries.filter { YearMonth.from(it.date) == next }
        val target = when {
            next == today?.let(YearMonth::from) -> today
            else -> inMonth.maxOfOrNull { it.date } ?: next.atDay(1)
        }
        return copy(month = next, selected = target)
    }

    private val NIGHT_ENDS: LocalTime = LocalTime.of(4, 0)
}
