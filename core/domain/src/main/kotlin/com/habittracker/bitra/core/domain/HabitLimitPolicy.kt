package com.habittracker.bitra.core.domain

import com.habittracker.bitra.core.model.Habit

/**
 * 만들 수 있는 습관 수와 참여할 수 있는 함께 채우는 병 수를 정한다
 * (2026-12-09 결정, 2026-12-15 무료 회원 직접 만들기를 2개로 늘렸다가 2026-12-16 구독 전환을 위해 다시 1개로).
 *
 * - 비회원: 습관 1개. 더 만들려면 로그인.
 * - 무료 회원: 내가 직접 만든 습관 1개(함께 채우는 병을 만들어도 이 1개에 센다) + 다른 사람이 만든 병 참여 1개.
 * - 구독자(`UNLIMITED_HABITS`): 제한 없음. 구독자의 참여 한도는 아직 정하지 않아 제한을 두지 않는다.
 *
 * 비로그인 맛보기 제한과 유료 제한을 한 곳에서 다뤄서, 결제를 붙일 때 화면 코드는 바뀌지 않고 [Entitlements]만 달라지게 한다.
 */
class HabitLimitPolicy(
    private val guestLimit: Int = DEFAULT_GUEST_LIMIT,
    private val signedInFreeLimit: Int? = DEFAULT_SIGNED_IN_FREE_LIMIT,
    private val freeJoinLimit: Int? = DEFAULT_FREE_JOIN_LIMIT,
) {

    /** 직접 만들 수 있는 최대 습관 수. null이면 제한 없음. */
    fun maxHabits(account: Account, entitlements: Entitlements): Int? = when {
        entitlements.has(Feature.UNLIMITED_HABITS) -> null
        account is Account.SignedIn -> signedInFreeLimit
        else -> guestLimit
    }

    /** [ownedCount]: 내가 직접 만든 습관 수 (참여한 병은 세지 않는다). */
    fun checkCreate(ownedCount: Int, account: Account, entitlements: Entitlements): HabitCreation {
        val limit = maxHabits(account, entitlements)
        return when {
            limit == null || ownedCount < limit -> HabitCreation.Allowed
            account is Account.Guest -> HabitCreation.NeedsSignIn
            else -> HabitCreation.NeedsUpgrade
        }
    }

    /** [joinedCount]: 지금 참여 중인 다른 사람의 함께 채우는 병 수. */
    fun checkJoin(joinedCount: Int, account: Account, entitlements: Entitlements): HabitCreation = when {
        account is Account.Guest -> HabitCreation.NeedsSignIn
        entitlements.has(Feature.UNLIMITED_HABITS) -> HabitCreation.Allowed
        freeJoinLimit == null || joinedCount < freeJoinLimit -> HabitCreation.Allowed
        else -> HabitCreation.NeedsUpgrade
    }

    /**
     * 구독이 끝나 한도를 넘는 습관의 id (2026-12-23 결정). 이 습관은 기록을 볼 수는 있지만 구슬을 담지 못한다.
     * 직접 만든 것과 참여한 병을 따로 세어, 각각 먼저 만들어진 것부터 한도만큼 남긴다. 남긴 습관을 지우면 다음 습관이 풀린다.
     * 비회원은 구독이 있을 수 없으므로 잠그지 않는다.
     */
    fun lockedHabits(habits: List<Habit>, account: Account, entitlements: Entitlements): Set<String> {
        if (account !is Account.SignedIn || entitlements.has(Feature.UNLIMITED_HABITS)) return emptySet()
        val (joined, owned) = habits
            .filter { it.isActive }
            .sortedWith(compareBy<Habit> { it.createdAt }.thenBy { it.id })
            .partition { it.isShared && it.sharedOwnerUid != null && it.sharedOwnerUid != account.uid }
        return (owned.beyond(signedInFreeLimit) + joined.beyond(freeJoinLimit)).map { it.id }.toSet()
    }

    private fun List<Habit>.beyond(limit: Int?): List<Habit> = if (limit == null) emptyList() else drop(limit)

    companion object {
        const val DEFAULT_GUEST_LIMIT = 1

        /** 무료 회원이 직접 만들 수 있는 습관 수. */
        const val DEFAULT_SIGNED_IN_FREE_LIMIT: Int = 1

        /** 무료 회원이 참여할 수 있는 다른 사람의 함께 채우는 병 수. */
        const val DEFAULT_FREE_JOIN_LIMIT: Int = 1
    }
}

/** 새 습관을 만들려 할 때의 결과. 화면은 이 값에 따라 생성 화면, 로그인 시트, 결제 시트를 띄운다. */
sealed interface HabitCreation {
    data object Allowed : HabitCreation

    data object NeedsSignIn : HabitCreation

    data object NeedsUpgrade : HabitCreation
}
