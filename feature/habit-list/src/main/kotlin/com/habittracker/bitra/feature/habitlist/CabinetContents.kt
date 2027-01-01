package com.habittracker.bitra.feature.habitlist

import androidx.compose.runtime.Immutable
import com.habittracker.bitra.core.model.DiaryHalf
import com.habittracker.bitra.core.model.EventBead

/**
 * 보관함 왼쪽 칸에 비치는 것 (2027-01-01 사용자 승인). 지난 다이어리는 반년이 지나야 생겨 처음 쓰는 사람의 칸이 내내 비므로,
 * 첫날부터 나무 구슬이 담긴 그릇을 두고 받은 기념일 구슬([beads], 최근 것부터)을 그 위에 얹는다.
 * 지난 다이어리가 생기면 그릇이 비켜서고 최근 권([books], 오래된 것부터)이 꽂힌다.
 */
@Immutable
data class CabinetContents(
    val books: List<DiaryHalf> = emptyList(),
    val beads: List<EventBead> = emptyList(),
)
