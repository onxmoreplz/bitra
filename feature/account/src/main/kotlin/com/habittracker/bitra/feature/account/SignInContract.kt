package com.habittracker.bitra.feature.account

import com.habittracker.bitra.core.data.repository.GoogleCredential

/** 로그인 시트. 두 번째 습관을 만들려 하거나 설정에서 로그인을 누르면 열린다. */
data class SignInState(
    val isSigningIn: Boolean = false,
    val failed: Boolean = false,
    /** 네트워크가 없어 로그인할 수 없다. 연결되면 바로 풀린다. */
    val offline: Boolean = false,
)

sealed interface SignInIntent {
    data object ContinueWithGoogle : SignInIntent

    /** 계정 선택 창에서 계정을 골랐다. */
    data class PickGoogleAccount(val credential: GoogleCredential) : SignInIntent

    /** 계정 선택 창을 그냥 닫았다. */
    data object CloseGoogleAccountPicker : SignInIntent

    /** 계정 선택 창을 띄우지 못했다 (Google 계정이 없거나 네트워크 문제). */
    data object FailGoogleAccountPicker : SignInIntent

    data object Dismiss : SignInIntent

    data object OpenTerms : SignInIntent

    data object OpenPrivacyPolicy : SignInIntent
}

sealed interface SignInSideEffect {
    /** 계정 선택 창은 Activity가 필요해 화면(Route)이 띄운다. */
    data object OpenGoogleAccountPicker : SignInSideEffect

    data object Close : SignInSideEffect

    data class OpenLink(val url: String) : SignInSideEffect
}
