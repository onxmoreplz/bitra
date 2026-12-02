package com.habittracker.bitra.core.jarscene

import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

/**
 * 방 배경 사진: 나무 창틀이 있는 창과 창턱 (`res/drawable-nodpi/room_backdrop.jpg`, 1080×1440).
 *
 * 원본은 개발자가 제공한 참고 사진이다 (2026-12-02). 어두운 실내라 감마로 밝혔다.
 * 스토어 출시 전에 사용 권한(라이선스)을 확인하거나 직접 찍은 사진으로 바꿔야 한다.
 *
 * 3D 카메라로 트레이 바닥이 장면 높이의 0.73~0.90 에 오므로, 사진의 창턱 안쪽 모서리가
 * 장면 높이의 [SILL_TARGET] 에 오도록 [ZOOM] 배로 키워 위아래로 밀어 놓는다.
 * 카메라([JarSceneRenderer])를 바꾸면 두 값을 다시 맞춘다.
 */
private const val ZOOM = 1.45f
private const val SILL_IN_PHOTO = 0.80f // 사진 높이 중 창턱 안쪽 모서리 위치
private const val SILL_TARGET = 0.72f // 장면 높이 중 그 모서리를 놓을 위치

internal fun DrawScope.drawBackdrop(image: ImageBitmap) {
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
