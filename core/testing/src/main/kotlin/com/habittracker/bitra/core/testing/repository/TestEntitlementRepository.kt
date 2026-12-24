package com.habittracker.bitra.core.testing.repository

import com.habittracker.bitra.core.data.repository.EntitlementRepository
import com.habittracker.bitra.core.domain.Entitlements
import com.habittracker.bitra.core.domain.Feature
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** 가진 권한을 바로 정하는 저장소. */
class TestEntitlementRepository(vararg features: Feature) : EntitlementRepository {
    val state = MutableStateFlow(Entitlements(features.toSet()))
    override val entitlements: Flow<Entitlements> = state
}
