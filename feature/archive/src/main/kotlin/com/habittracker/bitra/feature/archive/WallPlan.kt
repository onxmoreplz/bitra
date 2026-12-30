package com.habittracker.bitra.feature.archive

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 보관함 위쪽 벽의 자리. 폭 412dp 에 맞춘 치수를 화면 폭에 맞춰 [unit] 배로 늘이고 줄인다.
 * 양쪽 끝은 아래에 선 진열장의 양 끝과 나란하다.
 */
@Immutable
internal data class WallPlan(val screen: Dp) {
    val unit: Float = (screen / DesignWidth).coerceIn(SMALLEST, LARGEST)

    /** 장식장 그림의 배율과, 그림자를 뺀 장의 왼쪽 끝과 높이. */
    private val cabinetScale: Float get() = CABINET_SCALE * unit
    val cabinetLeft: Dp get() = screen - VitrineSide - BeadCabinetArt.Shelf.body.width.dp * cabinetScale
    val cabinetHeight: Dp get() = BeadCabinetArt.Shelf.body.height.dp * cabinetScale

    /** 그림자까지 든 장식장 그림의 폭과 자리. */
    val pictureWidth: Dp get() = BeadCabinetArt.Shelf.picture.width.dp * cabinetScale
    val pictureLeft: Dp get() = cabinetLeft - BeadCabinetArt.Shelf.body.left.dp * cabinetScale
    val pictureTop: Dp get() = -BeadCabinetArt.Shelf.body.top.dp * cabinetScale

    /** 책 선반의 길이. 넓은 화면에서는 가운데가 비지 않게 더 길게 뺀다. */
    val shelfLength: Dp get() = maxOf(ShelfLength * unit, screen * WIDE_SHELF)

    /** 책의 바닥. 그 아래 판자의 밑과 장식장의 밑이 한 줄에 온다. */
    val bookFoot: Dp get() = cabinetHeight - PlankThickness * unit

    private companion object {
        val DesignWidth = 412.dp
        const val SMALLEST = 0.72f
        const val LARGEST = 1.4f
        const val CABINET_SCALE = 0.5f
        val ShelfLength = 160.dp
        val PlankThickness = 11.5.dp
        const val WIDE_SHELF = 0.388f
    }
}
