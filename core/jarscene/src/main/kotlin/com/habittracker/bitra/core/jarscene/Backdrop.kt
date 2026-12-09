package com.habittracker.bitra.core.jarscene

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

/**
 * 배경 사진: 밝은 벽, 나뭇잎 그림자, 연한 원목 선반 (`res/drawable-nodpi/room_backdrop.jpg`, 900×1081).
 *
 * 2026-12-09 시안 이미지(AI 생성)에서 병과 구슬을 지우고 만든 배경판이다. 스토어 출시 전에 사용 권한(라이선스)을
 * 확인하거나 직접 찍은 사진·그린 그림으로 바꿔야 한다.
 *
 * 병이 놓이는 선반 위 점이 사진 높이의 [SILL_IN_PHOTO] 에 있고, 그 점이 장면 높이의 [SILL_TARGET] 에 오도록
 * [ZOOM] 배로 키워 위아래로 밀어 놓는다. 병 그림 크기·위치([JarCanvas])를 바꾸면 두 값을 다시 맞춘다.
 */
private const val ZOOM = 1.05f
private const val SILL_IN_PHOTO = 0.742f // 사진 높이 중 병 밑면이 닿는 선반 위 위치
private const val SILL_TARGET = JarSceneLayout.FLOOR_FRACTION // 장면 높이 중 그 모서리를 놓을 위치

/**
 * [JarScene] 뒤에 까는 창가 사진. 장면과 같은 크기로 두면 사진의 창턱이 병 바닥 높이에 맞는다.
 * 장면 밖에 따로 둔 이유: 봉인 연출에서 장면만 작아져 선반으로 갈 때 배경은 그대로 있어야 해서.
 */
@Composable
fun JarSceneBackdrop(modifier: Modifier = Modifier) {
    val image = ImageBitmap.imageResource(R.drawable.room_backdrop)
    // 이 모듈은 foundation 없이 ui 만 쓰므로 Canvas 대신 크기만 차지하는 Layout 에 그린다
    Layout(modifier = modifier.drawBehind { drawBackdrop(image) }) { _, constraints ->
        layout(constraints.maxWidth, constraints.maxHeight) {}
    }
}

private fun DrawScope.drawBackdrop(image: ImageBitmap) {
    val height = size.height * ZOOM
    val width = image.width * height / image.height
    val top = size.height * SILL_TARGET - height * SILL_IN_PHOTO
    drawImage(
        image = image,
        dstOffset = IntOffset(((size.width - width) / 2f).roundToInt(), top.roundToInt()),
        dstSize = IntSize(width.roundToInt(), height.roundToInt()),
        filterQuality = FilterQuality.Medium,
    )
}

/** 장면 안 병의 자리. 장면 밖에서 병에 맞춰 무언가를 놓을 때(배경 창턱, 봉인 연출의 도착점) 쓴다. */
object JarSceneLayout {
    /** 병 바닥이 놓이는 높이: 장면 높이 중 위에서부터의 비율. */
    const val FLOOR_FRACTION = 0.72f

    /** 병 그림이 차지하는 장면 높이의 비율. 병 위쪽 끝은 [FLOOR_FRACTION] - 이 값이다. */
    const val JAR_HEIGHT_FRACTION = 0.56f
}
