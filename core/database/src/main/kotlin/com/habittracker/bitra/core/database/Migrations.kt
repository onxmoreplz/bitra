package com.habittracker.bitra.core.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** 1 → 2: 습관마다 병 크기(구슬 수)를 저장한다. 기존 습관은 기본 병(100알)이다. */
internal val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE habits ADD COLUMN jar_capacity INTEGER NOT NULL DEFAULT 100")
    }
}

/** 2 → 3: 습관마다 하루 최대 구슬 수를 저장한다. 기존 습관은 제한 없음(NULL)이다. */
internal val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE habits ADD COLUMN daily_limit INTEGER")
    }
}
