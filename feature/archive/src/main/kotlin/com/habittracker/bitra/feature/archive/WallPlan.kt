package com.habittracker.bitra.feature.archive

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** 보관함 위쪽 벽의 자리. 폭 412dp 의 시안을 화면 폭에 맞춰 [unit] 배로 늘이고 줄인다. */
@Immutable
internal data class WallPlan(val screen: Dp) {
    val unit: Float = (screen / DesignWidth).coerceIn(SMALLEST, LARGEST)

    /** 벽에 적는 글과 종이의 왼쪽 끝. */
    val start: Dp get() = Start * unit

    /** 장식장 그림의 폭과 왼쪽 끝. 그림에는 장 둘레의 그림자까지 들어 있다. */
    val cabinetWidth: Dp get() = CabinetWidth * unit
    val cabinetLeft: Dp get() = screen - (CabinetRight + CabinetWidth) * unit

    /** 왼쪽 벽: 장식장의 옆판에서 조금 떨어진 데까지. */
    val leftWall: Dp get() = cabinetLeft + CabinetEdge * unit

    /** 책 선반의 길이. 넓은 화면에서는 가운데가 비지 않게 더 길게 뺀다. */
    val shelfLength: Dp get() = maxOf(ShelfLength * unit, screen * WIDE_SHELF)

    private companion object {
        val DesignWidth = 412.dp
        const val SMALLEST = 0.72f
        const val LARGEST = 1.3f
        val Start = 56.dp
        val CabinetWidth = 188.dp
        val CabinetRight = 30.dp
        val CabinetEdge = 4.dp
        val ShelfLength = 162.dp
        const val WIDE_SHELF = 0.393f
    }
}
