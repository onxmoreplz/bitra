package com.habittracker.bitra.feature.habitdetail

import java.time.YearMonth

/** 한 해 보기 안의 "월 단위 보기" 상태 전이. 해를 넘기는 쪽은 [HabitDetailReducer] 에 있다. */
internal object BoardMonthReducer {
    private const val DECEMBER = 12

    /** "기록 보기"는 이번 달 월 보기로 연다 (2026-12-22). 이번 달에 담은 날이 있으면 그 마지막 날을 고른다. */
    fun open(state: HabitDetailState): HabitDetailState {
        val today = state.today ?: return state
        return state.showMonth(YearMonth.from(today))
    }

    /** 달로 바꾸면 고른 날의 달, 고른 날이 없으면 오늘의 달을 보여준다. 연으로 돌아가면 고른 날은 그대로 둔다. */
    fun chooseView(state: HabitDetailState, monthly: Boolean): HabitDetailState {
        val year = state.boardYear
        return when {
            year == null -> state
            !monthly -> state.copy(boardMonth = null)
            else -> {
                val month = state.selectedBoardDay?.takeIf { it.year == year }?.monthValue
                    ?: state.today?.takeIf { it.year == year }?.monthValue
                    ?: DECEMBER
                state.copy(boardMonth = month)
            }
        }
    }

    /** 시작한 달 이전, 이번 달 이후로는 넘기지 않는다. 해를 넘어가면 해도 함께 바뀐다. */
    fun move(state: HabitDetailState, delta: Int): HabitDetailState {
        val year = state.boardYear
        val month = state.boardMonth
        if (year == null || month == null) return state
        val current = YearMonth.of(year, month)
        val first = state.firstBoardMonth ?: current
        val last = state.today?.let(YearMonth::from) ?: current
        val moved = current.plusMonths(delta.toLong()).let {
            when {
                it.isBefore(first) -> first
                it.isAfter(last) -> last
                else -> it
            }
        }
        return state.showMonth(moved)
    }

    /** [month] 를 보여준다. 담은 날이 있으면 그 달의 마지막 날을 골라 카드를 채운다. */
    private fun HabitDetailState.showMonth(month: YearMonth): HabitDetailState {
        val latest = beadsByDay.keys.filter { YearMonth.from(it) == month }.maxOrNull()
        return copy(boardYear = month.year, boardMonth = month.monthValue, selectedBoardDay = latest)
    }
}
