package com.habittracker.bitra.feature.archive

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource

/**
 * 봉인한 병을 넣는 오크 진열장 (2026-12-30). 병이 늘면 층이 늘고, 층은 상판·칸·다리 토막 그림을 이어 그린다.
 * 가로는 가운데만 늘이고 줄여 기둥과 상판 끝의 모양이 그대로다. 그림은 `scripts/main/render_archive_room.py`.
 */
@Immutable
internal class VitrineImages(
    val top: ImageBitmap,
    private val bays: List<ImageBitmap>,
    val foot: ImageBitmap,
    val floor: ImageBitmap,
    val plate: ImageBitmap,
    val bowl: ImageBitmap,
) {
    /** 첫 그림은 상판 바로 아래라 벽 그림자가 막 시작한다. 그 아래 층은 나머지를 돌려 써 나뭇결이 되풀이되지 않는다. */
    fun bay(index: Int): ImageBitmap = if (index == 0) bays[0] else bays[1 + (index - 1) % (bays.size - 1)]
}

@Composable
internal fun rememberVitrineImages(): VitrineImages {
    val top = ImageBitmap.imageResource(R.drawable.archive_vitrine_top)
    val first = ImageBitmap.imageResource(R.drawable.archive_vitrine_bay_1)
    val second = ImageBitmap.imageResource(R.drawable.archive_vitrine_bay_2)
    val third = ImageBitmap.imageResource(R.drawable.archive_vitrine_bay_3)
    val foot = ImageBitmap.imageResource(R.drawable.archive_vitrine_foot)
    val floor = ImageBitmap.imageResource(R.drawable.archive_floor)
    val plate = ImageBitmap.imageResource(R.drawable.archive_plate)
    val bowl = ImageBitmap.imageResource(R.drawable.archive_bowl)
    return remember(top, first, second, third, foot, floor, plate, bowl) {
        VitrineImages(top, listOf(first, second, third), foot, floor, plate, bowl)
    }
}
