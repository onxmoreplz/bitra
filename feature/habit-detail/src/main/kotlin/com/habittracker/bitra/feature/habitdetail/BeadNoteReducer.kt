package com.habittracker.bitra.feature.habitdetail

import com.habittracker.bitra.core.model.BeadDrop

/** 구슬 메모 창 열기·입력·닫기. 저장 자체는 ViewModel 이 저장소에 맡긴다. */
internal object BeadNoteReducer {

    fun reduce(state: HabitDetailState, intent: HabitDetailNoteIntent): HabitDetailState =
        when (intent) {
            // 방금 담은 구슬 = 담은 순서의 마지막. 안내는 메모 창이 열리면 거둔다
            HabitDetailNoteIntent.AddNoteToLastBead ->
                state.openNote(state.drops.lastOrNull()).copy(showUndo = false)
            is HabitDetailNoteIntent.EditBeadNote -> state.openNote(state.drops.firstOrNull { it.id == intent.beadId })
            is HabitDetailNoteIntent.TypeBeadNote ->
                state.noteEditor?.let { state.copy(noteEditor = it.copy(text = BeadDrop.clipNote(intent.text))) }
                    ?: state
            HabitDetailNoteIntent.SaveBeadNote,
            HabitDetailNoteIntent.CancelBeadNote,
            -> state.copy(noteEditor = null)
        }

    private fun HabitDetailState.openNote(drop: BeadDrop?): HabitDetailState =
        if (drop == null) this else copy(noteEditor = BeadNoteForm(drop.id, drop.note.orEmpty(), drop.note != null))
}
