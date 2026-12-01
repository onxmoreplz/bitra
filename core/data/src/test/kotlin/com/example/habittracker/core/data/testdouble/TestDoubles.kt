package com.example.habittracker.core.data.testdouble

import com.example.habittracker.core.data.repository.AccountRepository
import com.example.habittracker.core.data.repository.EntitlementRepository
import com.example.habittracker.core.data.time.IdGenerator
import com.example.habittracker.core.data.time.TimeSource
import com.example.habittracker.core.domain.Account
import com.example.habittracker.core.domain.Entitlements
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

class TestAccountRepository(initial: Account = Account.Guest) : AccountRepository {
    override val account: MutableStateFlow<Account> = MutableStateFlow(initial)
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

