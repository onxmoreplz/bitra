package com.habittracker.bitra.core.data.repository

import com.habittracker.bitra.core.database.dao.HabitDao
import com.habittracker.bitra.core.domain.Account
import com.habittracker.bitra.core.domain.HabitCreation
import com.habittracker.bitra.core.domain.HabitLimitPolicy
import com.habittracker.bitra.core.data.sync.GuestHabitNotice
import com.habittracker.bitra.core.data.sync.Synchronizer
import com.habittracker.bitra.core.data.sync.attempt
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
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
    private val accountSync: AccountSync = AccountSync.NONE,
    /** 로그인하며 한도를 넘어 계정에 옮기지 못한 비회원 습관 수 (목록 화면 안내). */
    val guestNotice: GuestHabitNotice = GuestHabitNotice(),
) {
    suspend fun check(): HabitCreation {
        val account = accountRepository.account.value
        // 로그인 직후(앱 데이터를 지우고 다시 로그인한 경우 등) 서버의 습관을 아직 받지 않았으면 이 기기 수가 0 이라
        // 한도를 넘겨 만들 수 있었다. 세기 전에 한 번 받아 둔다. 못 받으면(오프라인) 그대로 세고,
        // 그렇게 만든 습관은 첫 동기화가 한도를 넘는 만큼 옮기지 않는다 (GuestHabitTrim, 2026-12-16)
        if (account is Account.SignedIn) accountSync.awaitFirstSync(account.uid)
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

/** 이 계정의 서버 기록을 한 번이라도 받았는지 확인하고, 아니면 받는다. 실패해도 예외를 던지지 않는다. */
interface AccountSync {
    suspend fun awaitFirstSync(uid: String)

    companion object {
        val NONE: AccountSync = object : AccountSync {
            override suspend fun awaitFirstSync(uid: String) = Unit
        }
    }
}

internal class SynchronizerAccountSync @Inject constructor(
    private val synchronizer: dagger.Lazy<Synchronizer>,
) : AccountSync {
    override suspend fun awaitFirstSync(uid: String) {
        val sync = synchronizer.get()
        if (sync.hasSynced(uid)) return
        // 오래 기다리게 하지 않는다. 못 받으면 첫 동기화의 한도 확인이 뒤에서 막는다
        attempt { withTimeoutOrNull(FIRST_SYNC_WAIT_MILLIS) { sync.sync(uid) } }
    }

    private companion object {
        const val FIRST_SYNC_WAIT_MILLIS = 5_000L
    }
}
