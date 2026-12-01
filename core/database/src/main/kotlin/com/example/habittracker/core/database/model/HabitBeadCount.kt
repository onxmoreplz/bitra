package com.example.habittracker.core.database.model

import androidx.room.ColumnInfo

/** 습관별 담긴(되돌리지 않은) 구슬 수. 목록 화면에서 병마다 진행도를 그릴 때 쓴다. */
data class HabitBeadCount(
    @ColumnInfo(name = "habit_id") val habitId: String,
    @ColumnInfo(name = "bead_count") val beadCount: Int,
)
