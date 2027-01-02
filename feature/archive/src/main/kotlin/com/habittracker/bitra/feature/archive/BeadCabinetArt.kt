package com.habittracker.bitra.feature.archive

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size

/**
 * 장식장 그림(`scripts/main/render_bead_cabinet.py`)의 자리. 단위는 그림의 dp 이고 스크립트의 치수와 같아야 한다.
 * 한 해의 구슬이 날짜순으로 앉는다. 생일을 알려 주면 생일 구슬도 제 날짜에 앉고, 아직이면 한 해의 구슬 뒤에서 묻는다.
 *
 * 같은 장을 두 모양으로 둔다: 가까이서 보는 [Page] 는 이름과 날짜를 적을 만큼 칸이 넓고, 보관함 맨 위의 [Shelf] 는
 * 벽에 매립한 가로로 낮은 장이다 (2027-01-02 사용자 시안).
 */
@Immutable
internal class BeadCabinetArt private constructor(
    val picture: Size,
    /** 장의 바깥 (둘레의 그림자를 뺀 자리). */
    val body: Rect,
    /** 칸의 둥근 모서리. */
    val round: Float,
    /** 구슬 그림의 한 변. */
    val bead: Float,
    /** 장의 칸 수. 구슬보다 많은 칸은 빈다. */
    val cells: Int,
    private val grid: Grid,
    private val eye: Eye,
) {
    /** 한 줄의 칸 수, 첫 칸의 자리, 칸마다 옆과 아래로 옮겨 가는 거리. */
    private class Grid(val columns: Int, val first: Rect, val step: Offset)

    /** 그림을 찍은 눈높이와, 구슬이 앉은 깊이에서의 배율. */
    private class Eye(val at: Offset, val depth: Float)

    /** [index] 번째 구슬의 칸. */
    fun cell(index: Int): Rect =
        grid.first.translate(index % grid.columns * grid.step.x, index / grid.columns * grid.step.y)

    /** 구슬이 [cell] 의 선반에 닿는 자리. 선반 안쪽이라 카메라의 원근만큼 눈높이 쪽으로 다가간다. */
    fun seat(cell: Rect): Offset = eye.at + (cell.bottomCenter - eye.at) * eye.depth

    /** 날짜를 적는 선반 앞면의 한가운데. 맨 아랫줄은 얇은 밑판에 적는다. */
    fun label(cell: Rect): Offset {
        val shelf = grid.step.y - cell.height
        return Offset(cell.center.x, minOf(cell.bottom + shelf / 2, body.bottom - FOOT_LABEL))
    }

    /** 첫 줄 위의 이름판. 여기에 해를 새긴다 (2026-12-31 사용자 요청). */
    val crown: Rect get() = Rect(body.left, body.top + CROWN_EDGE, body.right, grid.first.top - CROWN_EDGE)

    companion object {
        private const val CROWN_EDGE = 7f

        private const val FOOT_LABEL = 5f

        val Page = BeadCabinetArt(
            picture = Size(412f, 758f),
            body = Rect(24f, 12f, 388f, 705f),
            round = 8f,
            bead = 54f,
            cells = 32,
            grid = Grid(
                columns = 4,
                first = Rect(Offset(33f, 63f), Size(81.625f, 66f)),
                step = Offset(88.125f, 81f),
            ),
            eye = Eye(at = Offset(206f, 289.2f), depth = 330f / 334f),
        )

        val Shelf = BeadCabinetArt(
            picture = Size(752f, 262f),
            body = Rect(12f, 12f, 740f, 250f),
            round = 5f,
            bead = 54f,
            cells = 33,
            grid = Grid(
                columns = 11,
                first = Rect(Offset(24f, 24f), Size(58.545f, 66f)),
                step = Offset(64.545f, 74f),
            ),
            eye = Eye(at = Offset(376f, 107.2f), depth = 330f / 332.8f),
        )
    }
}
