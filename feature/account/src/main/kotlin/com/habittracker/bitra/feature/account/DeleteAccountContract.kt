package com.habittracker.bitra.feature.account

import com.habittracker.bitra.core.data.repository.GoogleCredential

/** 계정 삭제 확인과, 지운 뒤의 완료 화면. 한 화면에서 [deleted] 로 바뀐다. */
data class DeleteAccountState(
    val email: String? = null,
    val isDeleting: Boolean = false,
    val deleted: Boolean = false,
    val error: DeleteAccountError? = null,
    /** 네트워크가 없어 서버의 백업을 지울 수 없다. */
    val offline: Boolean = false,
)

enum class DeleteAccountError {
    /** 본인 확인 때 로그인한 계정과 다른 Google 계정을 골랐다. */
    WRONG_ACCOUNT,
    FAILED,
}

sealed interface DeleteAccountIntent {
    /** "계정 삭제" 를 눌렀다. 지우기 전에 Google 계정을 다시 골라 본인 확인을 한다. */
    data object ConfirmDelete : DeleteAccountIntent

    /** 본인 확인 창에서 계정을 골랐다. 이제 지운다. */
    data class PickGoogleAccount(val credential: GoogleCredential) : DeleteAccountIntent

    /** 본인 확인 창을 그냥 닫았다. 지우지 않는다. */
    data object CloseGoogleAccountPicker : DeleteAccountIntent

    /** 본인 확인 창을 띄우지 못했다. */
    data object FailGoogleAccountPicker : DeleteAccountIntent

    data object Cancel : DeleteAccountIntent

    /** 지운 뒤 "새 병 시작하기". */
    data object StartNewJar : DeleteAccountIntent

    /** "앱을 열 수 없나요?" 아래의 웹 삭제 요청 링크. */
    data object OpenWebDeletion : DeleteAccountIntent
}

sealed interface DeleteAccountSideEffect {
    /** 본인 확인용 Google 계정 선택 창. Activity 가 필요해 화면(Route)이 띄운다. */
    data object OpenGoogleAccountPicker : DeleteAccountSideEffect

    data object Close : DeleteAccountSideEffect

    data object OpenNewJar : DeleteAccountSideEffect

    data class OpenLink(val url: String) : DeleteAccountSideEffect
}
