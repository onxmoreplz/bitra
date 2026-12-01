package com.example.habittracker.core.domain

import com.example.habittracker.core.model.Syncable

/**
 * 로컬과 서버 기록을 id 기준으로 합친다.
 *
 * - id가 한쪽에만 있으면 그대로 남긴다. 비로그인 때 만든 기록이 로그인 후 올라가는 경로가 이것이다.
 * - 양쪽에 있으면 updatedAt이 더 늦은 쪽이 이긴다(last-write-wins).
 * - 시각까지 같으면 서버 쪽을 택한다. 여러 기기가 같은 결과로 수렴하게 하기 위해서다.
 *
 * 삭제도 deletedAt을 찍은 갱신이라서, 지운 기록이 다른 기기의 옛 사본에 의해 되살아나지 않는다.
 */
object SyncMerger {

    fun <T : Syncable> merge(local: List<T>, remote: List<T>): MergeResult<T> {
        val remoteById = remote.associateBy { it.syncId }
        val localById = local.associateBy { it.syncId }
        val merged = (localById.keys + remoteById.keys).map { id ->
            val l = localById[id]
            val r = remoteById[id]
            when {
                l == null -> requireNotNull(r)
                r == null -> l
                l.syncUpdatedAt > r.syncUpdatedAt -> l
                else -> r
            }
        }
        // 서버보다 새로운 로컬 기록만 올리면 된다
        val toUpload = merged.filter { item -> remoteById[item.syncId] != item }
        return MergeResult(merged = merged, toUpload = toUpload)
    }
}

data class MergeResult<T>(
    val merged: List<T>,
    val toUpload: List<T>,
)
