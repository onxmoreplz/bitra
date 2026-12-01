package com.example.habittracker.core.data.repository

import com.example.habittracker.core.domain.Account
import com.example.habittracker.core.domain.Entitlements
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import javax.inject.Inject

/** 로그인(Firebase Auth)을 붙이기 전까지 쓰는 구현. 항상 비로그인이다. */
internal class GuestAccountRepository @Inject constructor() : AccountRepository {
    override val account: StateFlow<Account> = MutableStateFlow<Account>(Account.Guest).asStateFlow()
}

/** 결제를 붙이기 전까지 쓰는 구현. 유료 권한이 없다. */
internal class FreeEntitlementRepository @Inject constructor() : EntitlementRepository {
    override val entitlements: Flow<Entitlements> = flowOf(Entitlements.NONE)
}
