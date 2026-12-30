package com.habittracker.bitra.feature.archive

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size

/**
 * 장식장 그림(`scripts/main/render_bead_cabinet.py`)의 자리. 단위는 그림의 dp 이고 스크립트의 치수와 같아야 한다.
 * 지붕 아래 넓은 칸은 생일 구슬의 자리고, 그 아래 다섯 칸 여섯 줄에 한 해의 구슬이 날짜순으로 앉는다.
 */
internal object BeadCabinetArt {
    const val WIDTH = 412f
    const val HEIGHT = 704f

    /** 장의 아래 끝. 그 밑은 벽에 진 그림자다. */
    const val FOOT = 650f

    const val COLUMNS = 5
    private const val ROWS = 6
    const val SLOTS = COLUMNS * ROWS

    private const val LEFT = 33f
    private const val CELL = 64f
    private const val DIVIDER = 6.5f
    private const val FIRST_ROW = 158f
    private const val OPENING = 68f
    private const val SHELF = 15f

    /** 통판을 둥글게 파낸 칸의 모서리. */
    const val ROUND = 8f

    val Crown = Rect(LEFT, 25f, 379f, 143f)

    /** [index] 번째 구슬의 칸. */
    fun cell(index: Int): Rect = Rect(
        offset = Offset(
            x = LEFT + index % COLUMNS * (CELL + DIVIDER),
            y = FIRST_ROW + index / COLUMNS * (OPENING + SHELF),
        ),
        size = Size(CELL, OPENING),
    )

    /** 구슬이 [cell] 의 선반에 닿는 자리. 선반 안쪽이라 카메라의 원근만큼 눈높이 쪽으로 다가간다. */
    fun seat(cell: Rect): Offset = Offset(
        x = EYE_X + (cell.center.x - EYE_X) * DEPTH,
        y = EYE_Y + (cell.bottom - EYE_Y) * DEPTH,
    )

    /** 날짜를 적는 선반 앞면의 한가운데. 지붕 칸은 튀어나온 턱 아래에, 맨 아랫줄은 얇은 밑판에 적는다. */
    fun label(cell: Rect): Offset {
        val drop = if (cell == Crown) SHELF - CROWN_LABEL else SHELF / 2
        return Offset(cell.center.x, minOf(cell.bottom + drop, FOOT - FOOT_LABEL))
    }

    private const val CROWN_LABEL = 4.5f
    private const val FOOT_LABEL = 5f
    private const val EYE_X = 206f
    private const val EYE_Y = 269.6f
    private const val DEPTH = 330f / 334f
}
