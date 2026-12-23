package com.habittracker.bitra.feature.diary

/** 다이어리 잠금 (2026-12-23): 설정에서 켜면 다이어리를 열 때 휴대폰 잠금(지문·PIN 등)을 확인한다. */
data class DiaryLockState(
    /** 설정을 읽었는지. 읽기 전에는 글도 잠금 화면도 보이지 않는다. */
    val isReady: Boolean = false,
    val isEnabled: Boolean = false,
    val isUnlocked: Boolean = false,
) {
    val isLocked: Boolean get() = isEnabled && !isUnlocked
}

sealed interface DiaryLockIntent {
    /** 휴대폰 주인임을 확인했다. */
    data object Unlock : DiaryLockIntent

    /** 다른 앱으로 가거나 화면을 껐다. */
    data object HideApp : DiaryLockIntent
}
