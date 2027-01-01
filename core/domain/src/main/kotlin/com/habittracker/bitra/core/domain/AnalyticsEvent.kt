package com.habittracker.bitra.core.domain

/**
 * 이용 통계로 보내는 사건의 전부다 (ANALYTICS-01).
 *
 * 사용자가 쓴 글을 담을 자리를 두지 않는다: 매개변수는 [Long] 이거나 여기에 정해 둔 말([AnalyticsCode])뿐이라
 * 습관 이름·메모·일기·이름·계정 값이 실려 나갈 수 없다.
 * 사건을 더할 때는 여기에 하위 타입을 하나 더하고, 이름은 사용자가 한 행동으로 짓는다 (과거형 snake_case).
 * `screen_view` 는 Firebase 가 정한 이름이라 예외다.
 */
sealed class AnalyticsEvent(
    val name: String,
    val params: Map<String, Long> = emptyMap(),
    val codes: Map<String, AnalyticsCode> = emptyMap(),
) {

    /** 새 습관(개인 병)을 만들었다. 병 크기(14/30/100)와 하루 한도를 보면 어떤 습관이 만들어지는지 안다. */
    data class HabitCreated(val jarBeads: Int, val dailyLimit: Int) : AnalyticsEvent(
        name = "habit_created",
        params = mapOf("jar_beads" to jarBeads.toLong(), "daily_limit" to dailyLimit.toLong()),
    )

    /** 구슬을 한 알 담았다. [shared] 는 함께 채우는 병인지, [fromWidget] 은 홈 화면 위젯에서 담았는지. */
    data class BeadDropped(val shared: Boolean, val fromWidget: Boolean = false) : AnalyticsEvent(
        name = "bead_dropped",
        params = mapOf("shared" to shared.asFlag(), "from_widget" to fromWidget.asFlag()),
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

    /** 화면을 봤다. */
    data class ScreenViewed(val screen: Screen) : AnalyticsEvent(
        name = "screen_view",
        codes = mapOf("screen_name" to screen),
    )

    /** 일기를 썼거나 고쳤다. 글 화면에 한 번 들어온 동안 한 번만 센다. */
    data object DiarySaved : AnalyticsEvent("diary_saved")

    /** 모래시계를 뒤집었다. */
    data class HourglassStarted(val minutes: Int) : AnalyticsEvent(
        name = "hourglass_started",
        params = mapOf("minutes" to minutes.toLong()),
    )

    /** 결제 시트가 열렸다. [source] 는 어느 화면에서 열었는지. */
    data class PaywallShown(val source: PaywallSource) : AnalyticsEvent(
        name = "paywall_shown",
        codes = mapOf("source" to source),
    )

    /** Play 구매 창이 열렸다. */
    data class PurchaseStarted(val plan: Plan) : AnalyticsEvent(
        name = "purchase_started",
        codes = mapOf("plan" to plan),
    )

    /** 구독을 누른 뒤의 끝. */
    data class PurchaseFinished(val outcome: PurchaseOutcome, val plan: Plan) : AnalyticsEvent(
        name = "purchase_finished",
        codes = mapOf("result" to outcome, "plan" to plan),
    )
}

/** 글자로 보낼 수 있는 값의 전부. 앱이 미리 정해 둔 말이라 사용자가 쓴 글이 섞일 수 없다. */
sealed interface AnalyticsCode {
    val code: String
}

enum class Screen(override val code: String) : AnalyticsCode {
    ONBOARDING("onboarding"),
    HABIT_LIST("habit_list"),
    HABIT_CREATE("habit_create"),
    HABIT_DETAIL("habit_detail"),
    JOIN_JAR("join_jar"),
    SETTINGS("settings"),
    LICENSES("licenses"),
    ARCHIVE("archive"),
    BEAD_CABINET("bead_cabinet"),
    HOURGLASS("hourglass"),
    DIARY("diary"),
    DIARY_BOOK("diary_book"),
    DIARY_FEED("diary_feed"),
    DIARY_ENTRY("diary_entry"),
    SIGN_IN("sign_in"),
    PAYWALL("paywall"),
    DELETE_ACCOUNT("delete_account"),
}

enum class PaywallSource(override val code: String) : AnalyticsCode {
    HABIT_LIST("habit_list"),
    HABIT_CREATE("habit_create"),
    HABIT_DETAIL("habit_detail"),
    SETTINGS("settings"),
    UNKNOWN("unknown"),
}

enum class Plan(override val code: String) : AnalyticsCode {
    MONTH("month"),
    YEAR("year"),
    OTHER("other"),
}

enum class PurchaseOutcome(override val code: String) : AnalyticsCode {
    PURCHASED("purchased"),
    PENDING("pending"),
    CANCELED("canceled"),
    FAILED("failed"),
    ALREADY_OWNED("already_owned"),
    NEEDS_SIGN_IN("needs_sign_in"),
}

private fun Boolean.asFlag(): Long = if (this) 1L else 0L
