package com.habittracker.bitra.feature.diary

import com.habittracker.bitra.core.model.DiaryEntry
import java.time.LocalDate

internal object DiaryListReducer {
    fun withEntries(state: DiaryListState, today: LocalDate, entries: List<DiaryEntry>): DiaryListState =
        state.copy(isLoading = false, today = today, entries = entries)
}

internal object DiaryEditorReducer {
    /** 저장된 글을 불러왔다. [today] 와 같은 날만 고칠 수 있다. */
    fun loaded(state: DiaryEditorState, entry: DiaryEntry?, today: LocalDate): DiaryEditorState =
        state.copy(
            isLoading = false,
            text = entry?.body.orEmpty(),
            canEdit = DiaryEntry.canEdit(state.date, today),
            saved = true,
        )

    fun reduce(state: DiaryEditorState, intent: DiaryEditorIntent): DiaryEditorState = when (intent) {
        is DiaryEditorIntent.ChangeText ->
            // 읽기 전용이거나 아직 불러오는 중이면 입력을 받지 않는다
            if (!state.canEdit || state.isLoading) {
                state
            } else {
                state.copy(text = DiaryEntry.clip(intent.text), saved = false)
            }
        DiaryEditorIntent.Flush -> state
    }

    /** [savedText] 를 저장했다. 그 사이 더 쓴 글이 있으면 아직 저장 전이다. */
    fun withSaved(state: DiaryEditorState, savedText: String): DiaryEditorState =
        state.copy(saved = DiaryEntry.normalize(state.text) == DiaryEntry.normalize(savedText))
}
