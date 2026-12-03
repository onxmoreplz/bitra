package com.habittracker.bitra.feature.account

import com.habittracker.bitra.core.data.repository.DeleteAccountResult

/** 계정 삭제 화면의 상태 전이 (MVI-03). 서버 결과는 [deleteFinished] 로 반영한다. */
object DeleteAccountReducer {
    fun reduce(state: DeleteAccountState, intent: DeleteAccountIntent): DeleteAccountState = when (intent) {
        DeleteAccountIntent.ConfirmDelete -> state.copy(isDeleting = true, error = null)
        DeleteAccountIntent.Cancel, DeleteAccountIntent.StartNewJar, DeleteAccountIntent.OpenWebDeletion -> state
    }

    fun deleteFinished(state: DeleteAccountState, result: DeleteAccountResult): DeleteAccountState = when (result) {
        DeleteAccountResult.DELETED -> state.copy(isDeleting = false, deleted = true)
        DeleteAccountResult.NEEDS_RECENT_SIGN_IN ->
            state.copy(isDeleting = false, error = DeleteAccountError.NEEDS_RECENT_SIGN_IN)
        DeleteAccountResult.FAILED -> state.copy(isDeleting = false, error = DeleteAccountError.FAILED)
    }
}
