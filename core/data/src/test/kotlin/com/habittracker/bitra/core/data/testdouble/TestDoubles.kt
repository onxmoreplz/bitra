package com.habittracker.bitra.core.data.testdouble

import com.habittracker.bitra.core.data.analytics.AnalyticsTracker
import com.habittracker.bitra.core.data.repository.AccountRepository
import com.habittracker.bitra.core.data.repository.DeleteAccountResult
import com.habittracker.bitra.core.data.repository.GoogleCredential
import com.habittracker.bitra.core.data.repository.SignInResult
import com.habittracker.bitra.core.data.repository.SignOutResult
import com.habittracker.bitra.core.data.repository.EntitlementRepository
import com.habittracker.bitra.core.data.time.IdGenerator
import com.habittracker.bitra.core.data.time.TimeSource
import com.habittracker.bitra.core.domain.Account
import com.habittracker.bitra.core.domain.AnalyticsEvent
import com.habittracker.bitra.core.domain.Entitlements
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

class TestAccountRepository(initial: Account = Account.Guest) : AccountRepository {
    override val account: MutableStateFlow<Account> = MutableStateFlow(initial)

    override suspend fun signIn(credential: GoogleCredential): SignInResult {
        account.value = Account.SignedIn("uid", credential.displayName, credential.email)
        return SignInResult.SIGNED_IN
    }

    override suspend fun signOut(force: Boolean): SignOutResult {
        account.value = Account.Guest
        return SignOutResult.SIGNED_OUT
    }

    override suspend fun deleteAccount(credential: GoogleCredential): DeleteAccountResult {
        account.value = Account.Guest
        return DeleteAccountResult.DELETED
    }
}

class TestEntitlementRepository(initial: Entitlements = Entitlements.NONE) : EntitlementRepository {
    val state: MutableStateFlow<Entitlements> = MutableStateFlow(initial)
    override val entitlements: Flow<Entitlements> = state
}

/** 호출할 때마다 1초씩 흐르는 시계. 담은 순서가 시각으로 구분되게 한다. */
class TickingClock(private var current: Instant) : Clock() {
    override fun getZone(): ZoneId = ZoneOffset.UTC

    override fun withZone(zone: ZoneId?): Clock = this

    override fun instant(): Instant = current.also { current = current.plus(Duration.ofSeconds(1)) }
}

fun timeSourceAt(start: String): TimeSource = TimeSource(TickingClock(Instant.parse(start)))

class SequentialIds(private val prefix: String = "id") : IdGenerator {
    private var next = 0

    override fun newId(): String = "$prefix${next++}"
}


/** 보낸 사건을 모아 둔다. */
class RecordingAnalyticsTracker(initial: Boolean = true) : AnalyticsTracker {
    override val enabled: MutableStateFlow<Boolean> = MutableStateFlow(initial)
    val events = mutableListOf<AnalyticsEvent>()

    override fun setEnabled(enabled: Boolean) {
        this.enabled.value = enabled
    }

    override fun log(event: AnalyticsEvent) {
        if (enabled.value) events += event
    }
}
