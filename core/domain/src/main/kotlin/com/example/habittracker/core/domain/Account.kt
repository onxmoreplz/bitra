package com.example.habittracker.core.domain

/** 현재 사용자 상태. 비로그인은 기기에만 저장하고, 로그인하면 서버에 백업·동기화한다. */
sealed interface Account {
    data object Guest : Account

    data class SignedIn(val uid: String) : Account
}
