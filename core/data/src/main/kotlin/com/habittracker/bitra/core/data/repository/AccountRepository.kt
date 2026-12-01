package com.habittracker.bitra.core.data.repository

import com.habittracker.bitra.core.domain.Account
import com.habittracker.bitra.core.domain.Entitlements
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface AccountRepository {
    val account: StateFlow<Account>
}

interface EntitlementRepository {
    val entitlements: Flow<Entitlements>
}
