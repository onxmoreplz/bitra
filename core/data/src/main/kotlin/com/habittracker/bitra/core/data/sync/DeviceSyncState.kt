package com.habittracker.bitra.core.data.sync

import com.habittracker.bitra.core.data.repository.DiaryGoalRepository
import com.habittracker.bitra.core.data.repository.FramePhotoRepository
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
    private val framePhotos: FramePhotoRepository,
) {
    /**
     * 로그아웃을 막아야 할 만큼 중요한 변경이 남았는가. 월 목표는 한 줄 글이라 못 올려도 로그아웃을 막지 않는다
     * (목표 규칙을 서버에 아직 게시하지 않았을 때 로그아웃이 영영 막히던 문제, 2026-12-21).
     */
    fun hasUnsentRecords(): Boolean = SyncKind.entries.any { it != SyncKind.GOAL && outbox.pending(it).isNotEmpty() }

    /** 다음 동기화를 이 계정의 첫 동기화처럼(양쪽 전체를 합치게) 만든다. 서버 기록이 사라졌을 수 있을 때 쓴다. */
    fun resyncEverythingNextTime() = cursors.clear()

    /** 이 기기의 습관·구슬 기록, 알림 설정, 액자 사진, 동기화 상태를 모두 지운다. 예약된 알림은 설정이 비면서 풀린다. */
    suspend fun eraseAll() {
        eraser.eraseAll()
        outbox.clear()
        cursors.clear()
        reminders.clear()
        diaryGoals.clear()
        framePhotos.remove()
    }
}
