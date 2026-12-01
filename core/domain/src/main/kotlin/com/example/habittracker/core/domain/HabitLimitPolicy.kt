package com.example.habittracker.core.domain

/**
 * 만들 수 있는 습관 수를 정한다.
 *
 * 비로그인 맛보기 제한과 나중의 유료 제한을 한 곳에서 다뤄서,
 * 결제를 붙일 때 화면 코드는 바뀌지 않고 [Entitlements]만 달라지게 한다.
 */
class HabitLimitPolicy(
    private val guestLimit: Int = DEFAULT_GUEST_LIMIT,
    private val signedInFreeLimit: Int? = DEFAULT_SIGNED_IN_FREE_LIMIT,
) {

    /** 만들 수 있는 최대 습관 수. null이면 제한 없음. */
    fun maxHabits(account: Account, entitlements: Entitlements): Int? = when {
        entitlements.has(Feature.UNLIMITED_HABITS) -> null
        account is Account.SignedIn -> signedInFreeLimit
        else -> guestLimit
    }

    fun checkCreate(activeHabitCount: Int, account: Account, entitlements: Entitlements): HabitCreation {
        val limit = maxHabits(account, entitlements)
        return when {
            limit == null || activeHabitCount < limit -> HabitCreation.Allowed
            account is Account.Guest -> HabitCreation.NeedsSignIn
            else -> HabitCreation.NeedsUpgrade
        }
    }

    companion object {
        const val DEFAULT_GUEST_LIMIT = 1

        /** 유료 기능을 붙이기 전까지는 로그인하면 제한 없음. 결제 도입 시 숫자로 바꾼다. */
        val DEFAULT_SIGNED_IN_FREE_LIMIT: Int? = null
    }
}

/** 새 습관을 만들려 할 때의 결과. 화면은 이 값에 따라 생성 화면, 로그인 시트, 결제 시트를 띄운다. */
sealed interface HabitCreation {
    data object Allowed : HabitCreation

    data object NeedsSignIn : HabitCreation

    data object NeedsUpgrade : HabitCreation
}
