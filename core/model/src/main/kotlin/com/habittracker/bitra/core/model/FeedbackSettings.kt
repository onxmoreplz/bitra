package com.habittracker.bitra.core.model

/** 구슬이 부딪힐 때의 소리·진동을 켤지. 기본은 둘 다 켬. */
data class FeedbackSettings(
    val soundsEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
)
