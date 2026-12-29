package com.habittracker.bitra.core.data.repository

import com.habittracker.bitra.core.database.dao.HabitDao
import com.habittracker.bitra.core.domain.Account
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** 구슬을 담는 사람. [shared] 는 함께 채우는 병인지, [uid] 는 그때의 로그인 계정(개인 병이면 없음). */
internal data class BeadOwner(val shared: Boolean, val uid: String?)

/** 이 습관에 담는 사람: 함께 채우는 병이면 로그인한 계정, 개인 병이면 주인 없음. */
internal class BeadOwners @Inject constructor(
    private val habitDao: HabitDao,
    private val accountRepository: AccountRepository,
) {
    /** 로그인한 계정. 로그인하지 않았으면 null. */
    val signedInUid: Flow<String?> = accountRepository.account.map { (it as? Account.SignedIn)?.uid }

    suspend fun ownerFor(habitId: String): BeadOwner {
        val shared = habitDao.observe(habitId).first()?.sharedJarId != null
        val uid = if (shared) (accountRepository.account.value as? Account.SignedIn)?.uid else null
        return BeadOwner(shared, uid)
    }
}
