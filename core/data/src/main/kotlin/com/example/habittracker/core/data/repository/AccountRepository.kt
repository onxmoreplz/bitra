package com.example.habittracker.core.data.repository

import com.example.habittracker.core.domain.Account
import com.example.habittracker.core.domain.Entitlements
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface AccountRepository {
    val account: StateFlow<Account>
}

interface EntitlementRepository {
    val entitlements: Flow<Entitlements>
}
