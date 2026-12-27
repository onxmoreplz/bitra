package com.habittracker.bitra.feature.archive

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.Lamp
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.drawNightHalo
import com.habittracker.bitra.core.designsystem.component.lampLit

/**
 * 보관함의 끝을 맺는 정물 (2026-12-27, `scripts/main/render_archive_still.py`): 리넨 위의 흙빛 화병과 마른 루나리아,
 * 구슬이 든 나무 그릇. 병이 적으면 화면 맨 아래에 서서 빈 바닥을 채우고, 병이 늘면 목록 끝으로 밀려난다.
 */
@Composable
internal fun ArchiveStill(image: ImageBitmap, light: RoomLight, screenWidth: Dp, modifier: Modifier = Modifier) {
    val width = stillWidth(screenWidth)
    Image(
        bitmap = image,
        contentDescription = null,
        alignment = Alignment.BottomEnd,
        contentScale = ContentScale.FillHeight,
        modifier = modifier
            .fillMaxWidth()
            .height(width * STILL_ASPECT)
            // 밤에는 화병 곁에 등 하나가 켜져 있다 (2026-12-28)
            .drawBehind {
                translate(left = size.width / 2f - width.toPx() * FROM_RIGHT) {
                    drawNightHalo(size.height, size.height * STILL_GLOW, light.darkness)
                }
            }
            .lampLit(light) {
                Lamp(
                    center = Offset(size.width - width.toPx() * FROM_RIGHT, size.height * STILL_LAMP),
                    radius = width.toPx(),
                )
            },
    )
}

internal fun stillWidth(screenWidth: Dp): Dp = (screenWidth * STILL_OF_SCREEN).coerceAtMost(WidestStill)

/**
 * 마지막 줄의 오른쪽이 가지가 뻗은 만큼 비어 있으면 가지를 그 옆으로 올린다. 줄과 정물이 겹쳐도 되는 높이다.
 * 병이 놓인 칸에는 가지가 닿지 않는다.
 */
internal fun stillOverlap(freeWidth: Dp, screenWidth: Dp): Dp {
    val width = stillWidth(screenWidth)
    return if (freeWidth >= width * BRANCHES) width * STILL_ASPECT * BARE_LEFT else 0.dp
}

/** 이 줄 아래에 놓이는 것이 [overlap] 만큼 위로 올라오게, 차지하는 높이를 그만큼 줄여 알린다. */
internal fun Modifier.overlappedBy(overlap: Dp): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val height = (placeable.height - overlap.roundToPx()).coerceAtLeast(placeable.height / LEAST_PART)
    layout(placeable.width, height) { placeable.place(0, 0) }
}

/** 내용이 화면보다 짧으면 마지막 것만 화면 맨 아래에 놓는다. 길면 목록 그대로다. */
internal object LastAtBottom : Arrangement.Vertical {
    override fun Density.arrange(totalSize: Int, sizes: IntArray, outPositions: IntArray) {
        var y = 0
        sizes.forEachIndexed { index, size ->
            outPositions[index] = if (index == sizes.lastIndex) maxOf(y, totalSize - size) else y
            y += size
        }
    }
}

// 그림은 412×400dp 로 렌더링했다
private const val STILL_ASPECT = 400f / 412f
private const val STILL_OF_SCREEN = 0.85f
private val WidestStill = 400.dp

/** 화병 곁의 등: 그림 오른쪽 끝에서의 거리(그림 폭의 비율), 높이, 뒤의 벽에 번지는 크기. */
private const val FROM_RIGHT = 0.36f
private const val STILL_LAMP = 0.5f
private const val STILL_GLOW = 0.95f

/** 가지는 그림의 오른쪽 이만큼에만 있다. */
private const val BRANCHES = 0.60f

/** 그림 왼쪽 위의 빈 높이. 이 아래로 나무 그릇이 놓인다. */
private const val BARE_LEFT = 0.58f

/** 겹쳐도 줄이 제 높이의 이만큼(1/n)은 차지한다. */
private const val LEAST_PART = 8
