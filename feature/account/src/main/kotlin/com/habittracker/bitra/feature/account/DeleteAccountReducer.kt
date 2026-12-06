package com.habittracker.bitra.feature.account

import com.habittracker.bitra.core.data.repository.DeleteAccountResult

/** 계정 삭제 화면의 상태 전이 (MVI-03). 서버 결과는 [deleteFinished] 로 반영한다. */
object DeleteAccountReducer {
    fun reduce(state: DeleteAccountState, intent: DeleteAccountIntent): DeleteAccountState = when (intent) {
        // 본인 확인 창이 떠 있는 동안에도 "지우는 중" 으로 두어 버튼을 다시 누르지 못하게 한다
        DeleteAccountIntent.ConfirmDelete -> state.copy(isDeleting = true, error = null)
        is DeleteAccountIntent.PickGoogleAccount -> state
        DeleteAccountIntent.CloseGoogleAccountPicker -> state.copy(isDeleting = false)
        DeleteAccountIntent.FailGoogleAccountPicker -> state.copy(isDeleting = false, error = DeleteAccountError.FAILED)
        DeleteAccountIntent.Cancel, DeleteAccountIntent.StartNewJar, DeleteAccountIntent.OpenWebDeletion -> state
    }

    fun deleteFinished(state: DeleteAccountState, result: DeleteAccountResult): DeleteAccountState = when (result) {
        DeleteAccountResult.DELETED -> state.copy(isDeleting = false, deleted = true)
        DeleteAccountResult.WRONG_ACCOUNT -> state.copy(isDeleting = false, error = DeleteAccountError.WRONG_ACCOUNT)
        DeleteAccountResult.FAILED -> state.copy(isDeleting = false, error = DeleteAccountError.FAILED)
    }
}
