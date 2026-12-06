package com.habittracker.bitra.core.data.repository

import com.habittracker.bitra.core.domain.Entitlements
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import javax.inject.Inject

/** 결제를 붙이기 전까지 쓰는 구현. 유료 권한이 없다. */
internal class FreeEntitlementRepository @Inject constructor() : EntitlementRepository {
    override val entitlements: Flow<Entitlements> = flowOf(Entitlements.NONE)
}
