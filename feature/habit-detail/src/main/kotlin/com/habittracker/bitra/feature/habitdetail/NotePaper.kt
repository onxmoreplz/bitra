package com.habittracker.bitra.feature.habitdetail

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * 메모를 적는 종이 (2026-12-22): 가장자리가 살짝 고르지 않은 두툼한 면지. 메모를 쓰는 시트에만 쓴다.
 * 그림(`note_paper.webp`, `scripts/note/make_note_paper.py`)의 가장자리는 그대로 두고 가운데만 늘여 어떤 크기에도 맞춘다.
 * 그림자는 종이 밖 [PAPER_MARGIN_DP] 까지 번지므로 둘레에 그만한 여백이 있어야 한다.
 */
@Composable
internal fun NotePaper(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val paper = ImageBitmap.imageResource(R.drawable.note_paper)
    Box(modifier = modifier.drawBehind { drawPaper(paper) }) { content() }
}

private fun DrawScope.drawPaper(paper: ImageBitmap) {
    val margin = PAPER_MARGIN_DP.dp.toPx()
    val edge = (PAPER_MARGIN_DP + PAPER_EDGE_DP).dp.toPx()
    val srcEdge = (PAPER_MARGIN_DP + PAPER_EDGE_DP) * PAPER_PX_PER_DP
    // 자르는 선: 바깥 → 가장자리 안쪽 → 반대쪽 가장자리 안쪽 → 바깥
    val srcX = intArrayOf(0, srcEdge, paper.width - srcEdge, paper.width)
    val srcY = intArrayOf(0, srcEdge, paper.height - srcEdge, paper.height)
    val dstX = cuts(size.width, margin, edge)
    val dstY = cuts(size.height, margin, edge)
    for (row in 0 until SLICES) {
        for (column in 0 until SLICES) {
            drawImage(
                image = paper,
                srcOffset = IntOffset(srcX[column], srcY[row]),
                srcSize = IntSize(srcX[column + 1] - srcX[column], srcY[row + 1] - srcY[row]),
                dstOffset = IntOffset(dstX[column], dstY[row]),
                dstSize = IntSize(dstX[column + 1] - dstX[column], dstY[row + 1] - dstY[row]),
                filterQuality = FilterQuality.Medium,
            )
        }
    }
}

/** 화면에서 자르는 선. 종이가 가장자리 두 개보다 작으면 가운데에서 만나게 한다. */
private fun cuts(length: Float, margin: Float, edge: Float): IntArray {
    val inner = minOf(edge, length / 2f + margin)
    return intArrayOf(
        (-margin).roundToInt(),
        (-margin + inner).roundToInt(),
        (length + margin - inner).roundToInt(),
        (length + margin).roundToInt(),
    )
}

/** 그림의 종이 둘레 그림자 자리(dp). 스크립트의 MARGIN 과 같다. */
private const val PAPER_MARGIN_DP = 12

/** 늘이지 않는 가장자리 폭(dp). */
private const val PAPER_EDGE_DP = 24

/** 그림의 1dp 가 몇 px 인지. 스크립트의 PX 와 같다. */
private const val PAPER_PX_PER_DP = 3
private const val SLICES = 3
internal val PaperInk = Color(0xFF2E2A25)
