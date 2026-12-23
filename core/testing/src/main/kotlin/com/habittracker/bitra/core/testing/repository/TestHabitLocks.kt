package com.habittracker.bitra.core.testing.repository

import com.habittracker.bitra.core.data.repository.HabitLocks
import kotlinx.coroutines.flow.MutableStateFlow

class TestHabitLocks : HabitLocks {
    override val lockedIds = MutableStateFlow(emptySet<String>())
}
