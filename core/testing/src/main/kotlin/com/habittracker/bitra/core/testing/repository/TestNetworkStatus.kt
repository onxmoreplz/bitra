package com.habittracker.bitra.core.testing.repository

import com.habittracker.bitra.core.data.network.NetworkStatus
import kotlinx.coroutines.flow.MutableStateFlow

/** 시험에서 네트워크를 끊었다 잇는다. */
class TestNetworkStatus(offline: Boolean = false) : NetworkStatus {
    override val offline = MutableStateFlow(offline)
}
