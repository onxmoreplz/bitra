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
 * 3 → 4 (2026-12-07): 병을 봉인한 시점(그때의 구슬 수)과 구슬마다 한 줄 메모를 저장한다.
 * 둘 다 기존 기록에는 없으므로 NULL(봉인한 적 없음, 메모 없음)이다.
 */
internal val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE habits ADD COLUMN sealed_at_beads INTEGER")
        db.execSQL("ALTER TABLE bead_drops ADD COLUMN note TEXT")
    }
}

/**
 * 모든 마이그레이션. 새 버전을 올리면 여기에 더한다.
 * `MigrationTest` 가 1번부터 현재 버전까지 빠짐없이 이어지는지, 옛 기록이 살아남는지 검사한다.
 */
internal val ALL_MIGRATIONS = listOf(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
