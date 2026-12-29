package com.habittracker.bitra.core.data.sync

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 변경 목록을 SharedPreferences 에 둔다. 키는 "종류:id", 값은 바꾼 시각(epoch millis).
 *
 * Room 테이블에 "올렸는지" 열을 더하지 않은 이유: DB 버전을 올리면 스키마 파일과 마이그레이션 테스트(TEST-04)가 따라오는데,
 * 이 목록은 잃어도 기록 자체는 남는다(로그인 후 첫 동기화가 전체를 다시 맞춘다). 그 무게를 들일 만큼 중요한 값이 아니다.
 * 앱이 DB 쓰기와 이 목록 쓰기 사이에 죽으면 그 변경 하나가 다음 전체 동기화 전까지 올라가지 않을 수 있다.
 */
@Singleton
internal class PreferencesSyncOutbox @Inject constructor(
    @ApplicationContext context: Context,
) : SyncOutbox {
    private val preferences = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
    private val lock = Any()
    private val signals =
        MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    init {
        // 없앤 종류(달력 일정, 2026-12-29)가 남아 있으면 영영 올라가지 않아 늘 "못 올린 기록"이 있는 것으로 보인다
        val prefixes = SyncKind.entries.map { prefix(it) }
        val retired = preferences.all.keys.filter { key -> prefixes.none { key.startsWith(it) } }
        if (retired.isNotEmpty()) preferences.edit().apply { retired.forEach { remove(it) } }.apply()
    }

    override val changes: Flow<Unit> = signals.asSharedFlow()

    override fun record(kind: SyncKind, id: String, updatedAt: Instant) {
        synchronized(lock) { preferences.edit().putLong(key(kind, id), updatedAt.toEpochMilli()).apply() }
        signals.tryEmit(Unit)
    }

    override fun pending(kind: SyncKind): Map<String, Instant> = synchronized(lock) {
        val prefix = prefix(kind)
        preferences.all
            .filterKeys { it.startsWith(prefix) }
            .mapNotNull { (key, value) ->
                (value as? Long)?.let { key.removePrefix(prefix) to Instant.ofEpochMilli(it) }
            }
            .toMap()
    }

    override fun markUploaded(kind: SyncKind, uploaded: Map<String, Instant>) = synchronized(lock) {
        val editor = preferences.edit()
        uploaded.forEach { (id, at) ->
            val key = key(kind, id)
            if (preferences.getLong(key, MISSING) == at.toEpochMilli()) editor.remove(key)
        }
        editor.apply()
    }

    override fun isEmpty(): Boolean = synchronized(lock) { preferences.all.isEmpty() }

    override fun clear() = synchronized(lock) { preferences.edit().clear().apply() }

    private fun key(kind: SyncKind, id: String) = prefix(kind) + id

    private fun prefix(kind: SyncKind) = "${kind.name}:"

    private companion object {
        const val FILE = "bitra_sync_outbox"
        const val MISSING = Long.MIN_VALUE
    }
}

/** 서버 기록 시각은 마이크로초까지 있어서 문자열(ISO-8601)로 둔다. */
@Singleton
internal class PreferencesSyncCursors @Inject constructor(
    @ApplicationContext context: Context,
) : SyncCursors {
    private val preferences = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    override fun lastPulled(uid: String, kind: SyncKind): Instant? =
        preferences.getString(key(uid, kind), null)?.let { runCatching { Instant.parse(it) }.getOrNull() }

    override fun setLastPulled(uid: String, kind: SyncKind, at: Instant) {
        preferences.edit().putString(key(uid, kind), at.toString()).apply()
    }

    override fun clear() {
        preferences.edit().clear().apply()
    }

    private fun key(uid: String, kind: SyncKind) = "$uid:${kind.name}"

    private companion object {
        const val FILE = "bitra_sync_cursors"
    }
}
