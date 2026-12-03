package com.habittracker.bitra.core.domain

/** 현재 사용자 상태. 비로그인은 기기에만 저장하고, 로그인하면 서버에 백업·동기화한다. */
sealed interface Account {
    data object Guest : Account

    /** [displayName]·[email] 은 Google 계정에서 받은 값이다. 설정 화면의 계정 줄과 삭제 확인 문구에 쓴다. */
    data class SignedIn(
        val uid: String,
        val displayName: String? = null,
        val email: String? = null,
    ) : Account
}
