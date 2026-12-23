package com.habittracker.bitra.feature.diary

import com.habittracker.bitra.core.model.DiaryEntry
import java.time.LocalDate

internal object DiaryEditorReducer {
    /** [date] 의 글을 폈다. 쓸 수 있는 날의 빈 글은 바로 편집 모드, 이미 쓴 글은 읽기 모드로 연다. */
    fun opened(date: LocalDate, entries: List<DiaryEntry>, today: LocalDate): DiaryEditorState {
        val body = entries.firstOrNull { it.date == date }?.body.orEmpty()
        val canEdit = DiaryEntry.canEdit(date, today)
        return DiaryEditorState(
            date = date,
            isLoading = false,
            text = body,
            canEdit = canEdit,
            isEditing = canEdit && body.isBlank(),
            startedFrom = body,
            isToday = date == today,
            older = entries.filter { it.date < date }.maxOfOrNull { it.date },
            newer = entries.filter { it.date > date }.minOfOrNull { it.date },
        )
    }

    fun reduce(state: DiaryEditorState, intent: DiaryEditorIntent): DiaryEditorState = when (intent) {
        is DiaryEditorIntent.ChangeText -> typed(state, intent.text)
        DiaryEditorIntent.StartEditing ->
            if (state.canEdit) state.copy(isEditing = true, startedFrom = state.text) else state
        DiaryEditorIntent.Finish ->
            if (state.asksBeforeFinishing) state.ask(DiaryQuestion.EraseAndRead) else state.copy(isEditing = false)
        DiaryEditorIntent.Leave ->
            if (state.asksBeforeFinishing) state.ask(DiaryQuestion.EraseAndClose) else state
        DiaryEditorIntent.AskRevert -> if (state.canRevert) state.ask(DiaryQuestion.Revert) else state
        DiaryEditorIntent.Confirm -> confirmed(state)
        DiaryEditorIntent.KeepWriting -> state.copy(question = null)
        // 넘기기는 글을 읽어 온 뒤 [opened] 가 바꾼다
        DiaryEditorIntent.TurnToOlder, DiaryEditorIntent.TurnToNewer, DiaryEditorIntent.Flush -> state
    }

    /** 읽기 전용이거나 아직 불러오는 중이면 입력을 받지 않는다. */
    private fun typed(state: DiaryEditorState, text: String): DiaryEditorState =
        if (!state.canEdit || state.isLoading) state else state.copy(text = DiaryEntry.clip(text), saved = false)

    private fun DiaryEditorState.ask(question: DiaryQuestion): DiaryEditorState = copy(question = question)

    private fun confirmed(state: DiaryEditorState): DiaryEditorState = when (state.question) {
        null -> state
        DiaryQuestion.Revert ->
            state.copy(text = state.startedFrom, question = null, isEditing = false, saved = false)
        DiaryQuestion.EraseAndRead, DiaryQuestion.EraseAndClose -> state.copy(question = null, isEditing = false)
    }

    /** [date] 의 글로 [savedText] 를 저장했다. 그 사이 더 쓴 글이 있으면 아직 저장 전이고, 다른 글로 넘겼으면 상관없다. */
    fun withSaved(state: DiaryEditorState, date: LocalDate, savedText: String): DiaryEditorState =
        if (state.date != date) {
            state
        } else {
            state.copy(saved = DiaryEntry.normalize(state.text) == DiaryEntry.normalize(savedText))
        }
}
