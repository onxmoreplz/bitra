package com.habittracker.bitra.core.domain

/**
 * 이용 통계로 보내는 사건의 전부다 (ANALYTICS-01).
 *
 * 글자를 담을 자리를 두지 않는다: 매개변수는 [Long] 뿐이라 습관 이름·메모·일기·이름·계정 값이 실려 나갈 수 없다.
 * 사건을 더할 때는 여기에 하위 타입을 하나 더하고, 이름은 사용자가 한 행동으로 짓는다 (과거형 snake_case).
 */
sealed class AnalyticsEvent(val name: String, val params: Map<String, Long> = emptyMap()) {

    /** 새 습관(개인 병)을 만들었다. 병 크기(14/30/100)와 하루 한도를 보면 어떤 습관이 만들어지는지 안다. */
    data class HabitCreated(val jarBeads: Int, val dailyLimit: Int) : AnalyticsEvent(
        name = "habit_created",
        params = mapOf("jar_beads" to jarBeads.toLong(), "daily_limit" to dailyLimit.toLong()),
    )

    /** 구슬을 한 알 담았다 (앱과 위젯 모두). [shared] 는 함께 채우는 병인지. */
    data class BeadDropped(val shared: Boolean) : AnalyticsEvent(
        name = "bead_dropped",
        params = mapOf("shared" to shared.asFlag()),
    )

    /** 가득 찬 병을 봉인했다. */
    data class JarSealed(val jarBeads: Int) : AnalyticsEvent(
        name = "jar_sealed",
        params = mapOf("jar_beads" to jarBeads.toLong()),
    )

    /** 비로그인이 두 번째 습관을 만들려다 로그인을 요구받았다. */
    data object HabitLimitSignIn : AnalyticsEvent("habit_limit_sign_in")

    /** 로그인한 무료 회원이 습관 한도에 닿아 결제를 요구받았다. */
    data object HabitLimitUpgrade : AnalyticsEvent("habit_limit_upgrade")

    /** 결제 시트가 열렸다. */
    data object PaywallShown : AnalyticsEvent("paywall_shown")
}

private fun Boolean.asFlag(): Long = if (this) 1L else 0L
