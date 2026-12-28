package com.habittracker.bitra.core.data.repository

import com.habittracker.bitra.core.domain.HabitLimitPolicy
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import javax.inject.Inject

/**
 * 무료 한도를 넘어 구슬을 담을 수 없는 습관: 구독이 끝났거나, 비회원 때 만든 습관을 계정에 옮겼을 때 (2026-12-23, 2026-12-28). 상세 화면·위젯·알림이 같은 목록을 본다.
 * 기록은 지우지도 가리지도 않으며, 다시 구독하면 바로 비워진다.
 */
interface HabitLocks {
    val lockedIds: Flow<Set<String>>
}

internal class SubscriptionHabitLocks @Inject constructor(
    habitRepository: HabitRepository,
    accountRepository: AccountRepository,
    entitlementRepository: EntitlementRepository,
    subscriptionStore: SubscriptionStore,
    limitPolicy: HabitLimitPolicy,
) : HabitLocks {
    override val lockedIds: Flow<Set<String>> = combine(
        habitRepository.observeHabits(),
        accountRepository.account,
        entitlementRepository.entitlements,
        subscriptionStore.isEnded,
    ) { habits, account, entitlements, ended ->
        if (ended) limitPolicy.lockedHabits(habits, account, entitlements) else emptySet()
    }.distinctUntilChanged()
}
