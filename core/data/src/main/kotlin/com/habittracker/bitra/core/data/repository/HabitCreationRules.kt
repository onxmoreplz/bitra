package com.habittracker.bitra.core.data.repository

import com.habittracker.bitra.core.domain.HabitCreation
import com.habittracker.bitra.core.domain.HabitLimitPolicy
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/** 습관을 더 만들 수 있는지: 지금 계정과 권한을 읽어 [HabitLimitPolicy] 에 묻는다. */
internal class HabitCreationRules @Inject constructor(
    private val accountRepository: AccountRepository,
    private val entitlementRepository: EntitlementRepository,
    private val limitPolicy: HabitLimitPolicy,
) {
    suspend fun check(activeHabitCount: Int): HabitCreation = limitPolicy.checkCreate(
        activeHabitCount = activeHabitCount,
        account = accountRepository.account.value,
        entitlements = entitlementRepository.entitlements.first(),
    )
}
