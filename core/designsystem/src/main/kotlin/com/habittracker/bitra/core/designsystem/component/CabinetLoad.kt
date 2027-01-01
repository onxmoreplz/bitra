package com.habittracker.bitra.core.designsystem.component

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.DiaryHalf

/**
 * 유리문 오크 장 안에 든 것. 왼쪽 칸에는 나무 구슬 그릇과 그 위에 얹은 기념일 구슬의 그림([beads], 최근 것부터),
 * 곁에 최근의 지난 다이어리([books], 오래된 것부터). 오른쪽 칸에는 봉인한 병의 구슬 모양([firstJar]·[secondJar]).
 */
@Immutable
class CabinetLoad(
    val books: List<DiaryHalf>,
    val beads: List<ImageBitmap>,
    val firstJar: BeadStyle?,
    val secondJar: BeadStyle?,
)

/** 그릇에 얹는 기념일 구슬의 수와, 꽂히는 지난 다이어리의 수. */
const val BOWL_BEADS = 5
const val CABINET_BOOKS = 3
