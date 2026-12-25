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
 * 4 → 5 (2026-12-07): 함께 채우는 병. 습관에 서버 병 id, 구슬에 담은 사람과 이 기기에 들어온 시각,
 * 그리고 병의 멤버 테이블. 기존 기록은 모두 개인 병이라 새 컬럼은 NULL 이다.
 */
internal val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE habits ADD COLUMN shared_jar_id TEXT")
        db.execSQL("ALTER TABLE bead_drops ADD COLUMN owner_uid TEXT")
        db.execSQL("ALTER TABLE bead_drops ADD COLUMN received_at INTEGER")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `jar_members` (`jar_id` TEXT NOT NULL, `uid` TEXT NOT NULL, " +
                "`display_name` TEXT NOT NULL, `color` TEXT NOT NULL, `joined_at` INTEGER NOT NULL, " +
                "`left_at` INTEGER, `account_deleted` INTEGER NOT NULL DEFAULT 0, PRIMARY KEY(`jar_id`, `uid`))",
        )
    }
}

/**
 * 5 → 6 (2026-12-09): 함께 채우는 병의 소유자. 이미 있는 함께 채우는 병은 가장 먼저 참여한 멤버(만든 사람)를 소유자로 채운다.
 */
internal val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE habits ADD COLUMN shared_owner_uid TEXT")
        db.execSQL(
            "UPDATE habits SET shared_owner_uid = (SELECT uid FROM jar_members " +
                "WHERE jar_members.jar_id = habits.shared_jar_id ORDER BY joined_at LIMIT 1) " +
                "WHERE shared_jar_id IS NOT NULL",
        )
    }
}

/** 6 → 7 (2026-12-12): 다이어리. 하루 한 편, 기존 기록에는 영향이 없다. */
internal val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `diary_entries` (`id` TEXT NOT NULL, `date_epoch_day` INTEGER NOT NULL, " +
                "`body` TEXT NOT NULL, `created_at` INTEGER NOT NULL, `updated_at` INTEGER NOT NULL, " +
                "`deleted_at` INTEGER, PRIMARY KEY(`id`))",
        )
    }
}

/** 7 → 8 (2026-12-22): 달력의 일정. 기존 기록에는 영향이 없다. */
internal val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `schedules` (`id` TEXT NOT NULL, `date_epoch_day` INTEGER NOT NULL, " +
                "`minute_of_day` INTEGER, `title` TEXT NOT NULL, `created_at` INTEGER NOT NULL, " +
                "`updated_at` INTEGER NOT NULL, `deleted_at` INTEGER, PRIMARY KEY(`id`))",
        )
    }
}

/** 8 → 9 (2026-12-22): 일정의 종류(생일 등)·매년 반복·알림. 이미 적은 일정은 보통 일정이다. */
internal val MIGRATION_8_9 = object : Migration(8, 9) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE schedules ADD COLUMN kind TEXT NOT NULL DEFAULT 'EVENT'")
        db.execSQL("ALTER TABLE schedules ADD COLUMN yearly INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE schedules ADD COLUMN reminder TEXT NOT NULL DEFAULT 'NONE'")
    }
}

/** 9 → 10 (2026-12-24): 여러 날에 걸친 일정과 끝나는 시각. 이미 적은 일정은 하루짜리이고 끝을 정하지 않은 것이다. */
internal val MIGRATION_9_10 = object : Migration(9, 10) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE schedules ADD COLUMN more_days INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE schedules ADD COLUMN end_minute_of_day INTEGER")
    }
}

/**
 * 모든 마이그레이션. 새 버전을 올리면 여기에 더한다.
 * `MigrationTest` 가 1번부터 현재 버전까지 빠짐없이 이어지는지, 옛 기록이 살아남는지 검사한다.
 */
internal val ALL_MIGRATIONS = listOf(
    MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7,
    MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10,
)
