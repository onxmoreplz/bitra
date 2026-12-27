package com.habittracker.bitra.core.data.sync

import com.habittracker.bitra.core.data.repository.DiaryGoalRepository
import com.habittracker.bitra.core.data.repository.ReminderRepository
import com.habittracker.bitra.core.database.LocalDataEraser
import javax.inject.Inject

/** 로그아웃·계정 삭제 때 다루는 이 기기의 기록과 동기화 상태. */
internal class DeviceSyncState @Inject constructor(
    private val eraser: LocalDataEraser,
    private val outbox: SyncOutbox,
    private val cursors: SyncCursors,
    private val reminders: ReminderRepository,
    private val diaryGoals: DiaryGoalRepository,
    private val vault: UnsentVault,
) {
    /** 종류마다 아직 서버에 못 올린 기록의 수 (없는 종류는 뺀다). 로그아웃 때 로그로 남겨 어느 종류가 막혔는지 본다. */
    fun unsent(): Map<SyncKind, Int> =
        SyncKind.entries.associateWith { outbox.pending(it).size }.filterValues { it > 0 }

    /** 못 올린 기록을 이 계정의 것으로 치워 둔다. 치워 둔 것이 있으면 true ([UnsentVault]). */
    suspend fun keepUnsent(uid: String): Boolean = vault.keep(uid)

    /** 계정을 지울 때: 전에 로그아웃하며 치워 둔 기록도 지운다. */
    suspend fun discardKept(uid: String) = vault.discard(uid)

    /** 다음 동기화를 이 계정의 첫 동기화처럼(양쪽 전체를 합치게) 만든다. 서버 기록이 사라졌을 수 있을 때 쓴다. */
    fun resyncEverythingNextTime() = cursors.clear()

    /** 이 기기의 습관·구슬 기록, 알림 설정, 동기화 상태를 모두 지운다. 예약된 알림은 설정이 비면서 풀린다. */
    suspend fun eraseAll() {
        eraser.eraseAll()
        outbox.clear()
        cursors.clear()
        reminders.clear()
        diaryGoals.clear()
    }
}
