package com.habittracker.bitra.core.database.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 구슬 한 알 = 한 행 (ARCH-05).
 *
 * habits 테이블로의 외래 키는 두지 않는다. 동기화 중 서버에서 구슬이 습관보다 먼저 도착할 수 있고,
 * 삭제는 소프트 삭제라서 cascade로 지울 일도 없기 때문이다. 조회 성능을 위해 인덱스만 둔다.
 */
@Entity(
    tableName = "bead_drops",
    indices = [Index(value = ["habit_id", "dropped_at"])],
)
data class BeadDropEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "habit_id") val habitId: String,
    @ColumnInfo(name = "dropped_at") val droppedAt: Long,
    @ColumnInfo(name = "rest_x") val restX: Float?,
    @ColumnInfo(name = "rest_y") val restY: Float?,
    @ColumnInfo(name = "rest_z") val restZ: Float?,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "deleted_at") val deletedAt: Long?,
    val note: String? = null,
    @ColumnInfo(name = "owner_uid") val ownerUid: String? = null,
    /** 이 기기에 들어온 시각. 서버로 보내지 않는다 (BeadDrop.receivedAt). */
    @ColumnInfo(name = "received_at") val receivedAt: Long? = null,
)
