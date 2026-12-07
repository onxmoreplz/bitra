package com.habittracker.bitra.core.database.model

import androidx.room.ColumnInfo
import androidx.room.Entity

/**
 * 함께 채우는 병의 멤버 (2026-12-07). 서버 `jars/{jarId}` 의 멤버 목록을 받아 두는 곳이다.
 * 화면은 Room 만 읽으므로, 구슬 색과 이름을 그리려면 이 기기에 멤버가 있어야 한다.
 * 떠나거나 계정을 지운 멤버도 지우지 않는다 (그 사람의 구슬이 병에 남는다).
 */
@Entity(tableName = "jar_members", primaryKeys = ["jar_id", "uid"])
data class JarMemberEntity(
    @ColumnInfo(name = "jar_id") val jarId: String,
    val uid: String,
    @ColumnInfo(name = "display_name") val displayName: String,
    val color: String,
    @ColumnInfo(name = "joined_at") val joinedAt: Long,
    @ColumnInfo(name = "left_at") val leftAt: Long?,
    @ColumnInfo(name = "account_deleted", defaultValue = "0") val accountDeleted: Boolean = false,
)
