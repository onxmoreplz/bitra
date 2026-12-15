package com.habittracker.bitra.feature.habitlist

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.PlankFace
import com.habittracker.bitra.core.designsystem.component.PlankHeight
import kotlin.math.roundToInt

/** 선반 위에 굴러 나온 구슬 두 알의 그림 (병 안 구슬과 같은 사진). */
internal class LooseBeads(val white: ImageBitmap, val wood: ImageBitmap)

/**
 * 가운데 병과 오른쪽 병 사이 판자 윗면에 구슬 두 알 (2026-12-16 시안): 앞쪽에 흰 구슬, 조금 뒤 오른쪽에 나무 구슬.
 * 병 칸이 셋으로 똑같이 나뉘므로 가운데 칸의 오른쪽 끝(선반 폭의 2/3) 바로 왼쪽에 둔다.
 */
internal fun Modifier.looseBeads(beads: LooseBeads): Modifier = drawWithContent {
    drawContent()
    val plankTop = size.height - PlankHeight.toPx()
    val inset = SHELF_INSET.toPx()
    val at = inset + (size.width - inset * 2) * LOOSE_BEADS_AT
    drawLooseBead(beads.white, Offset(at - LOOSE_BEAD_GAP.toPx(), plankTop + PlankFace.toPx() * LOOSE_FRONT))
    drawLooseBead(beads.wood, Offset(at + LOOSE_BEAD_GAP.toPx(), plankTop + PlankFace.toPx() * LOOSE_BACK))
}

/** [bottom] 은 구슬이 판자에 닿는 점. */
private fun DrawScope.drawLooseBead(image: ImageBitmap, bottom: Offset) {
    val diameter = LOOSE_BEAD_SIZE.toPx()
    drawOval(
        color = LooseShadow,
        topLeft = Offset(bottom.x - diameter * LOOSE_SHADOW_LEFT, bottom.y - diameter * LOOSE_SHADOW_RISE),
        size = Size(diameter * LOOSE_SHADOW_WIDTH, diameter * LOOSE_SHADOW_HEIGHT),
    )
    drawImage(
        image = image,
        dstOffset = IntOffset((bottom.x - diameter / 2f).roundToInt(), (bottom.y - diameter).roundToInt()),
        dstSize = IntSize(diameter.roundToInt(), diameter.roundToInt()),
        filterQuality = FilterQuality.High,
    )
}

private const val LOOSE_BEADS_AT = 0.63f

/** 벽 선반 판자가 화면 가장자리에서 떨어진 거리 (`WallShelf` 와 같다). */
private val SHELF_INSET = 24.dp
private val LooseShadow = Color(0x2E000000)
private val LOOSE_BEAD_SIZE = 10.dp
private val LOOSE_BEAD_GAP = 7.dp
private const val LOOSE_FRONT = 0.72f
private const val LOOSE_BACK = 0.48f
private const val LOOSE_SHADOW_LEFT = 0.35f
private const val LOOSE_SHADOW_RISE = 0.22f
private const val LOOSE_SHADOW_WIDTH = 0.95f
private const val LOOSE_SHADOW_HEIGHT = 0.36f
