package com.habittracker.bitra.feature.account

/** 로그인 시트의 상태 전이 (MVI-03). 서버 로그인 결과는 [signInFinished] 로 반영한다. */
object SignInReducer {
    fun reduce(state: SignInState, intent: SignInIntent): SignInState = when (intent) {
        // 버튼을 여러 번 눌러도 창은 한 번만 뜬다 (ViewModel이 isSigningIn 을 보고 무시)
        SignInIntent.ContinueWithGoogle -> state.copy(isSigningIn = true, failed = false)
        is SignInIntent.PickGoogleAccount -> state
        SignInIntent.CloseGoogleAccountPicker -> state.copy(isSigningIn = false)
        SignInIntent.FailGoogleAccountPicker -> state.copy(isSigningIn = false, failed = true)
        SignInIntent.Dismiss, SignInIntent.OpenTerms, SignInIntent.OpenPrivacyPolicy -> state
    }

    fun signInFinished(state: SignInState, succeeded: Boolean): SignInState =
        state.copy(isSigningIn = false, failed = !succeeded)
}
