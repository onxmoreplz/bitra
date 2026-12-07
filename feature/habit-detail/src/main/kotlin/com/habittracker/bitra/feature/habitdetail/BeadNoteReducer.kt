package com.habittracker.bitra.feature.habitdetail

import com.habittracker.bitra.core.model.BeadDrop

/** 구슬 메모 창 열기·입력·닫기. 저장 자체는 ViewModel 이 저장소에 맡긴다. */
internal object BeadNoteReducer {

    fun reduce(state: HabitDetailState, intent: HabitDetailNoteIntent): HabitDetailState =
        when (intent) {
            // 방금 담은 구슬 = 내가 담은 마지막 구슬 (함께 채우는 병이면 그 사이 상대 구슬이 왔을 수 있다).
            // 안내는 메모 창이 열리면 거둔다
            HabitDetailNoteIntent.AddNoteToLastBead ->
                state.openNote(state.drops.lastOrNull { state.shared?.isMine(it) ?: true }).copy(showUndo = false)
            is HabitDetailNoteIntent.EditBeadNote -> state.openNote(state.drops.firstOrNull { it.id == intent.beadId })
            is HabitDetailNoteIntent.TypeBeadNote ->
                state.noteEditor?.let { state.copy(noteEditor = it.copy(text = BeadDrop.clipNote(intent.text))) }
                    ?: state
            HabitDetailNoteIntent.SaveBeadNote,
            HabitDetailNoteIntent.CancelBeadNote,
            -> state.copy(noteEditor = null)
        }

    /** 함께 채우는 병에서 상대 구슬의 메모는 볼 수만 있다 (열지 않는다). */
    private fun HabitDetailState.openNote(drop: BeadDrop?): HabitDetailState = when {
        drop == null -> this
        shared != null && !shared.isMine(drop) -> this
        else -> copy(noteEditor = BeadNoteForm(drop.id, drop.note.orEmpty(), drop.note != null))
    }
}
