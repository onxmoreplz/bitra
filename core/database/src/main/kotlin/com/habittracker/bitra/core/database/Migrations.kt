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

/**
 * 모든 마이그레이션. 새 버전을 올리면 여기에 더한다.
 * `MigrationTest` 가 1번부터 현재 버전까지 빠짐없이 이어지는지, 옛 기록이 살아남는지 검사한다.
 */
internal val ALL_MIGRATIONS = arrayOf(MIGRATION_1_2, MIGRATION_2_3)
