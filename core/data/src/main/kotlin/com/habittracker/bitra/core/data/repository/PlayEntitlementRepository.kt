package com.habittracker.bitra.core.data.repository

import com.habittracker.bitra.core.domain.Account
import com.habittracker.bitra.core.domain.Entitlements
import com.habittracker.bitra.core.domain.Feature
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import javax.inject.Inject

/**
 * 구독자이면서 로그인한 사람에게만 유료 권한을 준다 (구독은 로그인 뒤에만 산다 — AGENTS.md 결제·등급 규칙).
 * 로그아웃하면 구독이 Play 에 남아 있어도 이 기기에서는 권한이 없고, 다시 로그인하면 돌아온다.
 */
internal class PlayEntitlementRepository @Inject constructor(
    accountRepository: AccountRepository,
    store: SubscriptionStore,
) : EntitlementRepository {
    override val entitlements: Flow<Entitlements> =
        combine(accountRepository.account, store.isSubscribed) { account, subscribed ->
            if (account is Account.SignedIn && subscribed) SUBSCRIBER else Entitlements.NONE
        }.distinctUntilChanged()

    private companion object {
        val SUBSCRIBER = Entitlements(setOf(Feature.UNLIMITED_HABITS))
    }
}
