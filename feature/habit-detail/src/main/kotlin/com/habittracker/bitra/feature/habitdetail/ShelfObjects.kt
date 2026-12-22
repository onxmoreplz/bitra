package com.habittracker.bitra.feature.habitdetail

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource

/**
 * 월 보기 받침 선반에 놓는 작은 소품 (2026-12-22): 모양 8가지 × 색 3가지 = [COUNT]가지 중 회원마다 하나.
 * 계정(uid)으로 정하므로 저장하지 않아도 기기를 바꾸거나 다시 로그인해도 같은 소품이 놓인다. uid 는 이 기기 안에서만 쓴다.
 * 종류가 [COUNT]가지라 다른 회원과 같은 소품이 나올 수는 있다. 그림은 `scripts/record/render_shelf_objects.py`.
 */
internal object ShelfObjects {
    private val images = intArrayOf(
        R.drawable.shelf_object_1_1, R.drawable.shelf_object_1_2, R.drawable.shelf_object_1_3,
        R.drawable.shelf_object_2_1, R.drawable.shelf_object_2_2, R.drawable.shelf_object_2_3,
        R.drawable.shelf_object_3_1, R.drawable.shelf_object_3_2, R.drawable.shelf_object_3_3,
        R.drawable.shelf_object_4_1, R.drawable.shelf_object_4_2, R.drawable.shelf_object_4_3,
        R.drawable.shelf_object_5_1, R.drawable.shelf_object_5_2, R.drawable.shelf_object_5_3,
        R.drawable.shelf_object_6_1, R.drawable.shelf_object_6_2, R.drawable.shelf_object_6_3,
        R.drawable.shelf_object_7_1, R.drawable.shelf_object_7_2, R.drawable.shelf_object_7_3,
        R.drawable.shelf_object_8_1, R.drawable.shelf_object_8_2, R.drawable.shelf_object_8_3,
    )

    val COUNT: Int = images.size

    /** 비로그인은 모두 첫 소품(조약돌)이다. */
    const val GUEST = 0

    /** 비슷한 uid 라도 고르게 흩어지도록 해시를 한 번 더 섞는다. */
    fun indexFor(uid: String?): Int {
        if (uid == null) return GUEST
        val hash = uid.hashCode()
        val mixed = (hash xor (hash ushr HALF_BITS)) * SPREAD
        return ((mixed xor (mixed ushr HALF_BITS)) and Int.MAX_VALUE) % COUNT
    }

    @DrawableRes
    fun imageOf(index: Int): Int = images[index.coerceIn(0, COUNT - 1)]

    private const val HALF_BITS = 16
    private const val SPREAD = 0x45D9F3B
}

/** 받침 선반 자리 ([modifier] 가 크기를 정한다). 오른쪽에 소품 하나가 선반 윗면 가운데쯤에 선다. */
@Composable
internal fun LedgeWithObject(index: Int, modifier: Modifier = Modifier) {
    val image = ImageBitmap.imageResource(ShelfObjects.imageOf(index))
    Spacer(
        modifier = modifier.drawBehind {
            val unit = size.width / RecordBoard.Month.width
            val center = Offset(OBJECT_X, OBJECT_FOOT - ART_FOOT + ART_HEIGHT / 2f) * unit
            drawCentered(image, center, Size(ART_WIDTH, ART_HEIGHT) * unit)
        },
    )
}

// 판 단위 (판 폭 345). 그림은 64×60 이고 소품 밑면이 위에서 50 에 있다
private const val OBJECT_X = 286f
private const val OBJECT_FOOT = 17f
private const val ART_WIDTH = 64f
private const val ART_HEIGHT = 60f
private const val ART_FOOT = 50f
