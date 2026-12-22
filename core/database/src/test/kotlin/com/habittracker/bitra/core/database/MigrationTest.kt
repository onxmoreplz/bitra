package com.habittracker.bitra.core.database

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * 옛 버전으로 만든 DB를 지금 앱이 열 때 기록이 그대로 남는지 검사한다.
 *
 * 1. 저장소에 커밋된 스키마(`schemas/…/N.json`)의 CREATE 문으로 N 버전 DB를 실제 SQLite에 만들고 구슬 기록을 넣는다.
 * 2. 앱과 같은 마이그레이션 목록으로 Room을 연다. Room은 열 때 마이그레이션 결과가 현재 엔티티와 같은지 검증하고,
 *    다르면 예외를 던진다. 그래서 컬럼 하나라도 빠뜨린 마이그레이션은 여기서 실패한다.
 * 3. 넣어 둔 습관·구슬이 그대로 읽히는지, 새 컬럼에 기본값이 들어갔는지 본다.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MigrationTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @After
    fun tearDown() {
        context.deleteDatabase(DB_NAME)
    }

    @Test
    fun everyVersionUpgradesToTheCurrentOneKeepingBeads() = runTest {
        for (version in 1 until CURRENT_VERSION) {
            context.deleteDatabase(DB_NAME)
            createDatabaseAt(version)
            val database = Room.databaseBuilder(context, HabitTrackerDatabase::class.java, DB_NAME)
                .addMigrations(*ALL_MIGRATIONS.toTypedArray())
                .allowMainThreadQueries()
                .build()
            try {
                val habit = database.habitDao().getAll().single()
                assertEquals("v$version: 습관 이름", "Read", habit.title)
                assertEquals("v$version: 병 크기 기본값", DEFAULT_CAPACITY, habit.jarCapacity)
                assertNull("v$version: 하루 한도 기본값", habit.dailyLimit)
                assertNull("v$version: 봉인한 적 없음", habit.sealedAtBeads)
                assertNull("v$version: 개인 병", habit.sharedJarId)
                val drops = database.beadDropDao().getAll().sortedBy { it.id }
                assertEquals("v$version: 구슬 수", 2, drops.size)
                assertEquals("v$version: 정지 위치", REST_X, drops.first().restX!!, 0f)
                assertNull("v$version: 되돌린 구슬 표시", drops.first().deletedAt)
                assertEquals("v$version: 되돌린 구슬 표시", DELETED_AT, drops.last().deletedAt)
                assertNull("v$version: 메모 없음", drops.first().note)
                assertNull("v$version: 구슬 주인 없음", drops.first().ownerUid)
                assertEquals("v$version: 멤버 없음", 0, database.jarMemberDao().getAll().size)
                assertEquals("v$version: 다이어리 없음", 0, database.diaryDao().getAll().size)
                assertEquals("v$version: 일정 없음", 0, database.scheduleDao().getAll().size)
            } finally {
                database.close()
            }
        }
    }

    @Test
    fun migrationsCoverEveryStepUpToTheNewestSchema() {
        // 버전을 올리면 KSP가 새 스키마 파일을 만든다. 그 버전까지 한 칸씩 빠짐없이 이어져야 한다
        val steps = ALL_MIGRATIONS.map { it.startVersion to it.endVersion }
        assertEquals((1 until CURRENT_VERSION).map { it to it + 1 }, steps)
    }

    /** 커밋된 스키마로 [version] 버전 DB를 만들고 습관 하나, 구슬 두 알(하나는 되돌림)을 넣는다. */
    private fun createDatabaseAt(version: Int) {
        val schema = JSONObject(schemaFile(version).readText()).getJSONObject("database")
        val path = context.getDatabasePath(DB_NAME).apply { parentFile?.mkdirs() }
        val db = SQLiteDatabase.openOrCreateDatabase(path, null)
        try {
            val entities = schema.getJSONArray("entities")
            for (i in 0 until entities.length()) {
                val entity = entities.getJSONObject(i)
                val table = entity.getString("tableName")
                db.execSQL(entity.getString("createSql").replace(TABLE_NAME_TOKEN, table))
                val indices = entity.optJSONArray("indices") ?: continue
                for (j in 0 until indices.length()) {
                    db.execSQL(indices.getJSONObject(j).getString("createSql").replace(TABLE_NAME_TOKEN, table))
                }
            }
            val setup = schema.getJSONArray("setupQueries")
            for (i in 0 until setup.length()) db.execSQL(setup.getString(i))
            // 1 버전부터 있던 컬럼만 쓴다. 이후 버전 컬럼은 마이그레이션이 채워야 한다
            db.execSQL(
                "INSERT INTO habits (id, title, subtitle, start_epoch_day, bead_style, created_at, updated_at, " +
                    "deleted_at) VALUES ('h1', 'Read', NULL, 20000, 'WOOD', 1, 1, NULL)",
            )
            db.execSQL(
                "INSERT INTO bead_drops (id, habit_id, dropped_at, rest_x, rest_y, rest_z, updated_at, deleted_at) " +
                    "VALUES ('b1', 'h1', 10, $REST_X, 0.01, 0.0, 10, NULL), " +
                    "('b2', 'h1', 20, NULL, NULL, NULL, 30, $DELETED_AT)",
            )
            db.version = version
        } finally {
            db.close()
        }
    }

    private fun schemaFile(version: Int) = File(SCHEMA_DIR, "$version.json")

    private companion object {
        const val DB_NAME = "migration-test.db"
        const val SCHEMA_DIR = "schemas/com.habittracker.bitra.core.database.HabitTrackerDatabase"
        const val TABLE_NAME_TOKEN = "\${TABLE_NAME}"
        const val DEFAULT_CAPACITY = 100
        const val REST_X = 0.012f
        const val DELETED_AT = 30L

        /** 커밋된 스키마 파일 중 가장 높은 버전 = 앱의 현재 DB 버전. */
        val CURRENT_VERSION: Int = File(SCHEMA_DIR).listFiles().orEmpty()
            .mapNotNull { it.name.removeSuffix(".json").toIntOrNull() }
            .max()
    }
}
