package com.habittracker.bitra.feature.account

/** 계정 삭제 확인과, 지운 뒤의 완료 화면. 한 화면에서 [deleted] 로 바뀐다. */
data class DeleteAccountState(
    val email: String? = null,
    val isDeleting: Boolean = false,
    val deleted: Boolean = false,
    val error: DeleteAccountError? = null,
)

enum class DeleteAccountError {
    /** 보안상 다시 로그인해야 지울 수 있다. */
    NEEDS_RECENT_SIGN_IN,
    FAILED,
}

sealed interface DeleteAccountIntent {
    data object ConfirmDelete : DeleteAccountIntent

    data object Cancel : DeleteAccountIntent

    /** 지운 뒤 "새 병 시작하기". */
    data object StartNewJar : DeleteAccountIntent

    /** "앱을 열 수 없나요?" 아래의 웹 삭제 요청 링크. */
    data object OpenWebDeletion : DeleteAccountIntent
}

sealed interface DeleteAccountSideEffect {
    data object Close : DeleteAccountSideEffect

    data object OpenNewJar : DeleteAccountSideEffect

    data class OpenLink(val url: String) : DeleteAccountSideEffect
}
