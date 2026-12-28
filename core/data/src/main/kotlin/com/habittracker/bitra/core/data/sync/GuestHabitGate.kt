package com.habittracker.bitra.core.data.sync

import com.habittracker.bitra.core.data.repository.EntitlementRepository
import com.habittracker.bitra.core.data.repository.SubscriptionStore
import com.habittracker.bitra.core.domain.Account
import com.habittracker.bitra.core.domain.HabitLimitPolicy
import com.habittracker.bitra.core.domain.SubscriptionStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 이 계정의 첫 동기화에서 옮겨 온 이 기기의 습관이 무료 한도를 넘는지 보고, 넘은 수를 화면에 알린다 (2026-12-16, 2026-12-28 지우지 않음).
 * 세는 규칙은 [com.habittracker.bitra.core.domain.GuestHabitOverflow].
 */
interface GuestHabitGate {
    /** 이 계정이 직접 만들 수 있는 습관 수. null 이면 제한 없음. 구독 여부를 아직 모르면 예외를 던진다 (안내하지 않는다). */
    suspend fun ownedLimit(uid: String): Int?

    /** 옮겼지만 한도를 넘어 기록만 볼 수 있는 습관 수를 알린다. */
    fun overLimit(count: Int)

    companion object {
        /** 한도를 두지 않는다 (테스트·한도와 무관한 동기화용). */
        val UNLIMITED: GuestHabitGate = object : GuestHabitGate {
            override suspend fun ownedLimit(uid: String): Int? = null

            override fun overLimit(count: Int) = Unit
        }
    }
}

/** 옮겼지만 무료 한도를 넘은 비회원 습관 수. 목록 화면이 한 번 안내하고 [acknowledge] 로 지운다. 앱을 다시 켜면 사라진다. */
@Singleton
class GuestHabitNotice @Inject constructor() {
    private val count = MutableStateFlow(0)
    val overLimit: StateFlow<Int> = count.asStateFlow()

    fun add(over: Int) {
        count.value += over
    }

    fun acknowledge() {
        count.value = 0
    }
}

/** 구독 상태는 계정 저장소를 거쳐 동기화와 서로 물려 있어(의존 순환) 쓸 때 꺼낸다 ([dagger.Lazy]). */
internal class PolicyGuestHabitGate @Inject constructor(
    private val subscriptionStore: dagger.Lazy<SubscriptionStore>,
    private val entitlementRepository: dagger.Lazy<EntitlementRepository>,
    private val limitPolicy: HabitLimitPolicy,
    private val notice: GuestHabitNotice,
) : GuestHabitGate {

    override suspend fun ownedLimit(uid: String): Int? {
        // 구독자에게 한도를 넘었다고 잘못 알리지 않게, 구매 내역을 먼저 확인한다
        val store = subscriptionStore.get()
        store.refresh()
        check(store.status.value !is SubscriptionStatus.Unverified) { "subscription not verified yet" }
        return limitPolicy.maxHabits(Account.SignedIn(uid), entitlementRepository.get().entitlements.first())
    }

    override fun overLimit(count: Int) = notice.add(count)
}
