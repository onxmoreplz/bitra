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
 * 방 배경 사진: 나무 창틀이 있는 창과 창턱 (`res/drawable-nodpi/room_backdrop.jpg`, 800×1392).
 *
 * 원본은 개발자가 제공한 참고 사진이다 (2026-12-02). 오른쪽 열린 창문짝을 잘라내고 창턱을 아래로 늘렸다.
 * 2026-12-03 다시 넣으면서 원목 창가는 선명하게 두고 조금 밝혔으며, 창밖 풍경(나무·언덕)만 흐리고 옅게 했다
 * (처음엔 너무 어둡다, 다음엔 너무 희미하다는 의견 반영).
 * 스토어 출시 전에 사용 권한(라이선스)을 확인하거나 직접 찍은 사진으로 바꿔야 한다.
 *
 * 3D 카메라로 병 바닥이 장면 높이의 0.76 쯤에 오므로, 사진의 창턱 안쪽 모서리가
 * 장면 높이의 [SILL_TARGET] 에 오도록 [ZOOM] 배로 키워 위아래로 밀어 놓는다.
 * 카메라([JarSceneRenderer])를 바꾸면 두 값을 다시 맞춘다.
 */
private const val ZOOM = 1.505f
private const val SILL_IN_PHOTO = 0.732f // 사진 높이 중 창턱 안쪽 모서리 위치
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
}
