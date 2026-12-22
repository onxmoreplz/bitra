package com.habittracker.bitra.feature.habitlist

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

/**
 * 오늘 구슬을 담은 병의 표시: 병목에 삼끈을 두 바퀴 감아 앞 오른쪽에 나비 매듭을 짓고, 한 꼬리에 크래프트지 이름표를 꿴다
 * (2026-12-11 실물 사진 느낌, 2026-12-16 시안의 넓은 입구 병·나비 매듭으로 다시 그림).
 * 그림(`jar_tag.webp`)은 `scripts/main/render_props.py` 가 종이 섬유 결·가장자리 두께·구멍·잉크 체크·삼끈 꼬임과 그림자까지 그려 만든다.
 * 그림은 병목 중심을 원점으로 병 칸 너비(1)를 단위로 한 사각형을 덮으므로, 칸 크기가 달라도 같은 모양으로 걸린다.
 * 상수는 스크립트의 `X0, Y0, X1, Y1` 과 같아야 한다.
 */
internal fun DrawScope.drawJarTag(tag: ImageBitmap, alpha: Float = 1f) {
    if (alpha <= 0f) return
    val unit = size.width
    val neck = Offset(size.width / 2f, size.height * NECK_Y)
    drawImage(
        image = tag,
        dstOffset = IntOffset((neck.x + unit * ASSET_LEFT).roundToInt(), (neck.y + unit * ASSET_TOP).roundToInt()),
        dstSize = IntSize((unit * ASSET_WIDTH).roundToInt(), (unit * ASSET_HEIGHT).roundToInt()),
        alpha = alpha,
        filterQuality = FilterQuality.High,
    )
}

/** 병 그림의 잘록한 목(그림 y 162px)이 병 상자 높이에서 차지하는 자리. */
private const val NECK_Y = 0.1733f
private const val ASSET_LEFT = -0.21f
private const val ASSET_TOP = -0.08f
private const val ASSET_WIDTH = 0.73f
private const val ASSET_HEIGHT = 0.60f
