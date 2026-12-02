package com.habittracker.bitra.core.jarscene

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * 창 너머 풍경: 안개 낀 아침 들판 사진을 심도로 흐린 것 (`res/drawable-nodpi/window_view.jpg`).
 *
 * 원본은 Poly Haven "Spruit Sunrise" HDRI(CC0)를 창 방향으로 원근 투영해 자른 뒤, 노출을 맞추고
 * 가우시안 블러로 실내 초점 사진처럼 흐렸다. 장면이 투명하게 지워지므로 3D 벽에 뚫린 창 구멍([RoomRig])으로만 보인다.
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

private val WarmTint = Color(0x14FF9A3C)
private val VignetteEdge = Color(0x2E1A0E04)
private const val VIGNETTE_START = 0.55f

/**
 * 장면 위에 얹는 마감 색감: 참고 사진들의 공통점인 따뜻한 빛 번짐과 가장자리가 살짝 어두운 렌즈 느낌.
 * 3D 장면은 그대로 두고 Compose 가 한 번만 덧그리므로 프레임 비용이 거의 없다.
 */
internal fun DrawScope.drawWarmGrade() {
    drawRect(WarmTint)
    drawRect(
        Brush.radialGradient(
            VIGNETTE_START to Color.Transparent,
            1f to VignetteEdge,
            center = Offset(size.width / 2f, size.height / 2f),
            radius = maxOf(size.width, size.height),
        ),
    )
}
