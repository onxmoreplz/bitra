package com.habittracker.bitra.core.database.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 시각은 epoch millis, 날짜는 epoch day(Long)로 저장한다.
 * TypeConverter 없이 SQLite 기본 타입만 써서 Firestore 문서와도 같은 형태로 주고받기 위해서다.
 */
@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey val id: String,
    val title: String,
    val subtitle: String?,
    @ColumnInfo(name = "start_epoch_day") val startEpochDay: Long,
    @ColumnInfo(name = "bead_style") val beadStyle: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "deleted_at") val deletedAt: Long?,
    @ColumnInfo(name = "jar_capacity", defaultValue = "100") val jarCapacity: Int = 100,
    @ColumnInfo(name = "daily_limit") val dailyLimit: Int? = null,
    @ColumnInfo(name = "sealed_at_beads") val sealedAtBeads: Int? = null,
    @ColumnInfo(name = "shared_jar_id") val sharedJarId: String? = null,
    @ColumnInfo(name = "shared_owner_uid") val sharedOwnerUid: String? = null,
)
