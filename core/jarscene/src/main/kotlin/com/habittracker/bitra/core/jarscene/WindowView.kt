package com.habittracker.bitra.core.jarscene

import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * 창 너머 풍경: 산골 창 사진의 유리 부분을 잘라 심도로 흐린 것 (`res/drawable-nodpi/window_view.jpg`).
 *
 * 원본은 개발자가 제공한 참고 사진이다 (2026-12-02). 스토어 출시 전에 사용 권한(라이선스)을 확인하거나
 * 직접 찍은 사진·CC0 사진으로 바꿔야 한다. 이전 풍경은 Poly Haven "Spruit Sunrise"(CC0) 기반이었다.
 * 실내 초점 사진처럼 보이도록 가우시안 블러를 주고 노출을 조금 올렸다.
 * 장면이 투명하게 지워지므로 3D 벽에 뚫린 창 구멍([RoomRig])으로만 보인다.
 * 이미지 비율을 지키며 화면을 덮도록(cover) 가운데에 그린다.
 */
internal fun DrawScope.drawWindowView(image: ImageBitmap) {
    val scale = max(size.width / image.width, size.height / image.height)
    val width = (image.width * scale).roundToInt()
    val height = (image.height * scale).roundToInt()
    drawImage(
        image = image,
        dstOffset = IntOffset(((size.width - width) / 2f).roundToInt(), ((size.height - height) / 2f).roundToInt()),
        dstSize = IntSize(width, height),
        filterQuality = FilterQuality.Medium,
    )
}
