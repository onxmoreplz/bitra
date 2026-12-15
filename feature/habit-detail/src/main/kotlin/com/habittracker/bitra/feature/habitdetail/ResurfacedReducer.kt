package com.habittracker.bitra.feature.habitdetail

/** 되살린 옛 메모 조각 닫기·열기. 담을 때 고르는 일은 [HabitDetailState.resurfaceOnDrop] 이 한다. */
internal object ResurfacedReducer {

    fun reduce(state: HabitDetailState, intent: HabitDetailResurfaceIntent): HabitDetailState =
        when (intent) {
            HabitDetailResurfaceIntent.DismissResurfaced -> state.copy(resurfaced = null)
            HabitDetailResurfaceIntent.OpenResurfacedDay -> state.resurfaced?.let {
                state.copy(boardYear = it.date.year, boardMonth = null, selectedBoardDay = it.date, resurfaced = null)
            } ?: state
        }
}
