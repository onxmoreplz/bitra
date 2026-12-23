package com.habittracker.bitra.core.model

/**
 * 액자에 사진의 어디를 보일지. 액자 자리([ASPECT])를 꽉 채우는 가장 큰 네모가 [zoom] 1 이고, 그보다 크게만 당긴다.
 * [centerX]·[centerY] 는 보이는 자리의 가운데(사진 크기에 대한 비율).
 */
data class PhotoCrop(val centerX: Float = HALF, val centerY: Float = HALF, val zoom: Float = 1f) {

    /** [width]×[height] 사진에서 액자에 보일 네모 (px). 늘 사진 안에 들어간다. */
    fun window(width: Int, height: Int): PhotoWindow {
        val fitsByHeight = width > height * ASPECT
        val w = (if (fitsByHeight) height * ASPECT else width.toFloat()) / zoom
        val h = w / ASPECT
        return PhotoWindow(
            left = (centerX * width - w / 2).coerceIn(0f, (width - w).coerceAtLeast(0f)),
            top = (centerY * height - h / 2).coerceIn(0f, (height - h).coerceAtLeast(0f)),
            width = w,
            height = h,
        )
    }

    /** 손가락으로 끌고([panX]·[panY], 액자 자리 크기에 대한 비율) 벌린([zoomBy]) 뒤. 사진 밖으로는 나가지 않는다. */
    fun adjusted(width: Int, height: Int, panX: Float, panY: Float, zoomBy: Float): PhotoCrop {
        val zoomed = copy(zoom = (zoom * zoomBy).coerceIn(1f, MAX_ZOOM))
        val size = zoomed.window(width, height)
        val moved = zoomed.copy(
            centerX = centerX - panX * size.width / width,
            centerY = centerY - panY * size.height / height,
        )
        // 끝에 닿은 채 더 끈 만큼은 버린다: 되돌릴 때 바로 움직이게
        val window = moved.window(width, height)
        return moved.copy(
            centerX = (window.left + window.width / 2) / width,
            centerY = (window.top + window.height / 2) / height,
        )
    }

    companion object {
        /** 액자 사진 자리의 폭 : 높이. 매트 가운데 정사각 창이다 (2026-12-23, 4:5 에서 바꿈). */
        const val ASPECT = 1f
        const val MAX_ZOOM = 4f
        private const val HALF = 0.5f
    }
}

data class PhotoWindow(val left: Float, val top: Float, val width: Float, val height: Float)
