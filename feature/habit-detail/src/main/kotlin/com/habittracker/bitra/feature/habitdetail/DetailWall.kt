package com.habittracker.bitra.feature.habitdetail

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.drawPlankImage
import com.habittracker.bitra.core.jarscene.JarSceneLayout

private val FarDepth = 20.dp
private val NearDepth = 16.dp
private val FrontHeight = 12.dp
private const val SHELF_LEFT = 0.04f
private const val SHELF_WIDTH = 0.92f

/** 선반 그림 둘레의 그림자 여백. */
private val ShelfMargin = 12.dp

/** 상세 화면의 선반 그림 (`scripts/main/render_props.py`). [nativeWidth] 는 그림을 만든 판자 폭이다. */
internal enum class DetailPlank(@DrawableRes val image: Int, val nativeWidth: Dp) {
    /** 병이 서는 큰 선반: 윗면 36dp + 앞면 12dp. */
    Shelf(R.drawable.detail_shelf, 378.dp),

    /** 아래 보관 선반: 윗면 6dp + 앞면 12dp. */
    Ledge(R.drawable.detail_ledge, 363.dp),
}

/**
 * 상세 화면 바탕 (2026-12-15 시안): 흰 벽에 걸린 오크 선반 하나. 빛줄기는 두지 않는다.
 * 병 바닥(`JarSceneLayout.FLOOR_FRACTION`)이 선반 윗면에 오도록 놓는다. 봉인 연출은 장면만 움직인다.
 */
@Composable
internal fun DetailWall(modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier = modifier.background(Color.White)) {
        val floor = maxHeight * JarSceneLayout.FLOOR_FRACTION
        DetailShelf(
            plank = DetailPlank.Shelf,
            modifier = Modifier.offset(maxWidth * SHELF_LEFT, floor - FarDepth).size(
                width = maxWidth * SHELF_WIDTH,
                height = FarDepth + NearDepth + FrontHeight,
            ),
        )
    }
}

/**
 * 선반 판자 하나 (2026-12-22, 3D 렌더링). 큰 선반과 아래 보관 선반이 같이 쓴다.
 * 그림자는 [modifier] 가 정한 높이 밖으로 그린다.
 */
@Composable
internal fun DetailShelf(plank: DetailPlank, modifier: Modifier = Modifier) {
    val image = ImageBitmap.imageResource(plank.image)
    Box(modifier = modifier.drawBehind { drawPlankImage(image, plank.nativeWidth, ShelfMargin, size.width) })
}
