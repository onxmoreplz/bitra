package com.habittracker.bitra.feature.habitlist

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import com.habittracker.bitra.core.jarscene.R as JarR

/** 선반 병 둘레에 그리는 그림들 (2026-12-16 시안). 병마다 디코딩하지 않고 목록에서 한 벌을 나눠 쓴다 (2026-12-17). */
@Immutable
internal class ShelfJarArt(
    val tag: ImageBitmap,
    val coaster: ImageBitmap,
    val wallShadow: ImageBitmap,
)

@Composable
internal fun rememberShelfJarArt(): ShelfJarArt {
    val tag = ImageBitmap.imageResource(JarR.drawable.jar_tag)
    val coaster = ImageBitmap.imageResource(R.drawable.jar_coaster)
    val wallShadow = ImageBitmap.imageResource(R.drawable.jar_wall_shadow)
    return remember(tag, coaster, wallShadow) { ShelfJarArt(tag, coaster, wallShadow) }
}
