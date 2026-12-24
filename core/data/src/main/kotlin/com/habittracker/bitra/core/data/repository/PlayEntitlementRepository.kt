package com.habittracker.bitra.core.data.repository

import com.habittracker.bitra.core.domain.Account
import com.habittracker.bitra.core.domain.Entitlements
import com.habittracker.bitra.core.domain.Feature
import android.content.Context
import android.content.pm.ApplicationInfo
import android.provider.Settings
import dagger.hilt.android.qualifiers.ApplicationContext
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
    @ApplicationContext context: Context,
) : EntitlementRepository {
    // TODO(release): 개발 중 한도 우회. debuggable 빌드에서는 구독 없이도 모든 권한을 준다 (2026-12-14 요청).
    //  출시 전에 이 줄과 아래 분기를 지운다 (docs/release-checklist.md 0번). release 빌드에서는 켜지지 않는다
    //  구독이 없거나 끝난 상태를 debug 빌드에서 보려면: adb shell settings put global bitra_free 1 (되돌리기 0) 뒤 앱을 다시 켠다
    private val bypass = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0 &&
        Settings.Global.getInt(context.contentResolver, "bitra_free", 0) == 0

    override val entitlements: Flow<Entitlements> =
        combine(accountRepository.account, store.isSubscribed) { account, subscribed ->
            if (bypass || (account is Account.SignedIn && subscribed)) SUBSCRIBER else Entitlements.NONE
        }.distinctUntilChanged()

    private companion object {
        val SUBSCRIBER = Entitlements(setOf(Feature.UNLIMITED_HABITS, Feature.CALENDAR_ICONS))
    }
}
