package com.habittracker.bitra.core.data.repository

import com.habittracker.bitra.core.database.dao.HabitDao
import com.habittracker.bitra.core.domain.Account
import com.habittracker.bitra.core.domain.HabitCreation
import com.habittracker.bitra.core.domain.HabitLimitPolicy
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * 습관을 더 만들거나 함께 채우는 병에 더 참여할 수 있는지: 지금 계정과 권한, 이 기기의 기록을 읽어 [HabitLimitPolicy] 에 묻는다.
 * 센 수는 "내가 직접 만든 것"과 "다른 사람이 만든 병에 참여한 것"을 따로 본다 (소유자 기준, `Habit.sharedOwnerUid`).
 */
internal class HabitCreationRules @Inject constructor(
    private val habitDao: HabitDao,
    private val accountRepository: AccountRepository,
    private val entitlementRepository: EntitlementRepository,
    private val limitPolicy: HabitLimitPolicy,
) {
    suspend fun check(): HabitCreation {
        val account = accountRepository.account.value
        return limitPolicy.checkCreate(
            ownedCount = habitDao.countOwned(uidOf(account)),
            account = account,
            entitlements = entitlementRepository.entitlements.first(),
        )
    }

    suspend fun checkJoin(): HabitCreation {
        val account = accountRepository.account.value
        return limitPolicy.checkJoin(
            joinedCount = habitDao.countJoined(uidOf(account)),
            account = account,
            entitlements = entitlementRepository.entitlements.first(),
        )
    }

    /** 로그인한 계정. 아니면 null (비회원). 이 저장소가 계정을 따로 들고 있지 않아도 되게 여기서 알려 준다. */
    fun signedIn(): Account.SignedIn? = accountRepository.account.value as? Account.SignedIn

    private fun uidOf(account: Account): String = (account as? Account.SignedIn)?.uid.orEmpty()
}
