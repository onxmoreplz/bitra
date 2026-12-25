package com.habittracker.bitra.feature.habitlist

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.OliveStages
import com.habittracker.bitra.core.designsystem.component.BitraWalnut
import kotlin.math.roundToInt

/**
 * 묘목에서 다 자란 나무까지 (2026-12-26): 실 한 가닥에 21단계를 꿰고, 이름이 바뀌는 일곱 자리에 그 모습의 작은 나무를 세운다.
 * 지나온 나무는 제 색이고 아직 오지 않은 나무는 옅은 윤곽만 보인다. 실은 다음 단계까지 온 만큼([progress] 0~1) 더 짙다.
 */
@Composable
internal fun OliveTimeline(stage: Int, progress: Float, modifier: Modifier = Modifier) {
    val trees = ImageBitmap.imageResource(R.drawable.olive_timeline)
    Canvas(modifier = modifier.fillMaxWidth().height(TimelineHeight)) {
        val from = ThreadSide.toPx()
        val step = (size.width - from * 2) / (OliveStages.COUNT - 1)
        val y = size.height - BeadNow.toPx()
        drawLine(Ahead, Offset(from, y), Offset(size.width - from, y), ThreadWidth.toPx(), StrokeCap.Round)
        drawLine(
            BitraWalnut,
            Offset(from, y),
            Offset(from + step * (stage + progress), y),
            ThreadWidth.toPx(),
            StrokeCap.Round,
        )
        repeat(OliveStages.COUNT) { drawKnot(it, stage, Offset(from + step * it, y)) }
        OliveNamedStages.forEachIndexed { index, named ->
            drawSmallTree(trees, index, passed = stage >= named, x = from + step * named, bottom = y - TreeLift.toPx())
        }
    }
}

/** 단계 하나의 매듭. 이름이 바뀌는 자리는 조금 크고, 지금 자리는 흰 테를 두른 구슬이다. */
private fun DrawScope.drawKnot(index: Int, stage: Int, at: Offset) {
    val color = if (index <= stage) BitraWalnut else Ahead
    if (index == stage) {
        drawCircle(BitraWalnut.copy(alpha = HALO_ALPHA), radius = BeadNow.toPx(), center = at)
        drawCircle(Color.White, radius = BeadRing.toPx(), center = at)
        drawCircle(color, radius = BeadCore.toPx(), center = at)
    } else {
        val radius = if (index in OliveNamedStages) BeadNamed else BeadPlain
        drawCircle(color, radius = radius.toPx(), center = at)
    }
}

private fun DrawScope.drawSmallTree(trees: ImageBitmap, index: Int, passed: Boolean, x: Float, bottom: Float) {
    val cell = trees.width / OliveNamedStages.size
    val shown = IntSize(TreeCell.roundToPx(), (TreeCell.toPx() * trees.height / cell).roundToInt())
    drawImage(
        image = trees,
        srcOffset = IntOffset(cell * index, 0),
        srcSize = IntSize(cell, trees.height),
        dstOffset = IntOffset((x - shown.width / 2f).roundToInt(), (bottom - shown.height).roundToInt()),
        dstSize = shown,
        colorFilter = if (passed) null else ColorFilter.tint(Silhouette, BlendMode.SrcIn),
        filterQuality = FilterQuality.Medium,
    )
}

private val TimelineHeight = 88.dp
private val ThreadSide = 20.dp
private val ThreadWidth = 1.5.dp
private val TreeCell = 52.dp
private val TreeLift = 11.dp
private val BeadPlain = 1.7.dp
private val BeadNamed = 2.8.dp
private val BeadCore = 4.dp
private val BeadRing = 5.5.dp
private val BeadNow = 9.dp
private const val HALO_ALPHA = 0.22f
private val Ahead = Color(0xFFE3DCD2)
private val Silhouette = Color(0xFFEDE8E0)
