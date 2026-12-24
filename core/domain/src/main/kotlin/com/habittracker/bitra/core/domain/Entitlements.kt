package com.habittracker.bitra.core.domain

/**
 * 돈을 내거나 로그인해서 풀리는 기능. 화면과 ViewModel은 상품 ID를 직접 보지 않고 이것만 본다.
 * 결제(Play Billing) 상품과 기능의 대응은 서버에서 결정해서 내려준다.
 */
enum class Feature {
    UNLIMITED_HABITS,
    PREMIUM_SKINS,

    /** 달력 일정에 아이콘(생일·병원·점심 등) 붙이기 (2026-12-23 결정). */
    CALENDAR_ICONS,

    /** 습관 알림(푸시). 유료 로그인 회원 전용 (2026-12-02 결정). */
    HABIT_REMINDERS,
}

data class Entitlements(val features: Set<Feature>) {
    fun has(feature: Feature): Boolean = feature in features

    companion object {
        val NONE = Entitlements(emptySet())
    }
}
