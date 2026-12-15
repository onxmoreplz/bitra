package com.habittracker.bitra.feature.habitlist

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.OLIVE_POT_DEPTH
import com.habittracker.bitra.core.designsystem.component.PlankFace
import com.habittracker.bitra.core.designsystem.component.PlankFront
import com.habittracker.bitra.core.designsystem.component.PlankHeight
import com.habittracker.bitra.core.designsystem.component.WallShelf
import com.habittracker.bitra.core.designsystem.component.OliveStages
import com.habittracker.bitra.core.designsystem.component.OLIVE_SAUCER_LIFT
import com.habittracker.bitra.core.designsystem.component.drawOliveSaucer
import com.habittracker.bitra.core.designsystem.component.drawOliveStage
import com.habittracker.bitra.core.designsystem.component.drawOliveStageContactShadow
import com.habittracker.bitra.core.designsystem.component.rememberOliveStage

/** 나무 위에 남기는 여백 (2026-12-14: 나무 크기에 따라 이 여백만 둔다) */
private val TreeTopMargin = 24.dp

/**
 * 책장 윗면(책이 들어가지 않는 곳)과 그 위의 작은 올리브나무 화분.
 * 화분은 판자 윗면 위에 서고, 단계별 그림은 `OliveStages.kt` 가 맡는다 (안내 2장은 처음 그림 `OlivePlant.kt` 를 그대로 쓴다).
 * 오른쪽에는 가죽 다이어리가 놓여 있고(2026-12-12), 누르면 다이어리가 열린다.
 */
@Composable
internal fun BookcaseTop(oliveStage: Int, onOpenDiary: () -> Unit, modifier: Modifier = Modifier) {
    val plant = rememberOliveStage(oliveStage)
    val vase = ImageBitmap.imageResource(R.drawable.shelf_vase)
    val bead = ImageBitmap.imageResource(R.drawable.shelf_bead)
    val leaf = ImageBitmap.imageResource(R.drawable.shelf_leaf)
    val props = remember(vase, bead, leaf) { ShelfProps(vase, bead, leaf) }
    // 선반에 선 나무는 키에 맞춰 높이를 정하고, 바닥으로 내려간 뒤에는 선반에 설 수 있는 가장 큰 나무 높이로 고정한다 (다이어리 자리)
    val treeDp = OliveStages.heightDp(minOf(oliveStage, OliveStages.LAST_SHELF_STAGE)).dp
    val topHeight = treeDp + TreeTopMargin + PlankFront + PlankFace * OLIVE_POT_DEPTH
    Box(modifier = modifier.fillMaxWidth().height(topHeight)) {
        WallShelf(modifier = Modifier.align(Alignment.BottomCenter)) {}
        // 화분은 판자 뒤에 그리지 않고 위에 그려, 밑동이 판자에 가려지지 않게 한다 (2026-12-09)
        Canvas(modifier = Modifier.fillMaxWidth().height(topHeight)) {
            val potDepth = PlankFront.toPx() + PlankFace.toPx() * OLIVE_POT_DEPTH
            val floor = Offset(size.width * POT_X, size.height - potDepth)
            // 선반에 못 올라가는 큰 나무는 목록 끝 바닥에 서고(OliveFloor), 소품은 화분 자리를 기준으로 그대로 둔다
            val onShelf = OliveStages.isOnShelf(oliveStage)
            val potHalf = OliveStages.potWidthDp(minOf(oliveStage, OliveStages.LAST_SHELF_STAGE)).dp.toPx() / 2f
            drawShelfProps(props, floor, potHalf)
            if (!onShelf) return@Canvas
            val base = floor - Offset(0f, OLIVE_SAUCER_LIFT.dp.toPx())
            // 벽에 비친 그림자는 판자 뒤쪽 모서리 위까지만 그린다 (판자 윗면에 네모로 걸치지 않게)
            clipRect(bottom = size.height - PlankHeight.toPx()) {
                drawOliveStage(plant, base, oliveStage, shadow = true)
            }
            drawOliveSaucer(floor, oliveStage, front = false)
            drawOliveStageContactShadow(base, oliveStage)
            drawOliveStage(plant, base, oliveStage, shadow = false)
            drawOliveSaucer(floor, oliveStage, front = true)
        }
        Image(
            painter = painterResource(R.drawable.diary_book),
            contentDescription = stringResource(R.string.habit_list_diary),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                // 그림 아래 그림자·가름끈 자리만큼 판자 쪽으로 내린다 (padding 은 음수가 될 수 없어 offset 으로)
                .padding(end = BOOK_END, bottom = PlankFront + PlankFace * OLIVE_POT_DEPTH)
                .offset(y = BOOK_SINK)
                .width(BOOK_WIDTH)
                .clickable(role = Role.Button, onClick = onOpenDiary),
        )
    }
}

private const val POT_X = 0.25f

/** 맨 위 선반의 작은 소품 그림 (2026-12-16 시안, `scripts/main/make_main_props.py`). */
private class ShelfProps(val vase: ImageBitmap, val bead: ImageBitmap, val leaf: ImageBitmap)

/**
 * 화분 오른쪽에 도자기 꽃병과 원목 구슬, 화분 왼쪽 앞에 떨어진 올리브 잎 한 장 (2026-12-16 시안).
 * 그림은 1dp = 4px 이고, 각 그림의 바닥선이 판자 윗면 위([floor] 높이)에 닿게 놓는다.
 */
private fun DrawScope.drawShelfProps(props: ShelfProps, floor: Offset, potHalf: Float) {
    val vaseLeft = floor.x + potHalf + VASE_GAP.toPx()
    drawProp(props.vase, Offset(vaseLeft, floor.y + VASE_FOOT.toPx()))
    val vaseWidth = props.vase.width / PROP_PX * density
    drawProp(props.bead, Offset(vaseLeft + vaseWidth - BEAD_TUCK.toPx(), floor.y + BEAD_FOOT.toPx()))
    val leafWidth = props.leaf.width / PROP_PX * density
    drawProp(props.leaf, Offset(floor.x - potHalf - leafWidth + LEAF_TUCK.toPx(), floor.y + LEAF_FOOT.toPx()))
}

/** [bottomLeft] 은 그림 왼쪽 아래 모서리. */
private fun DrawScope.drawProp(image: ImageBitmap, bottomLeft: Offset) {
    val width = image.width / PROP_PX * density
    val height = image.height / PROP_PX * density
    drawImage(
        image = image,
        dstOffset = IntOffset(bottomLeft.x.roundToInt(), (bottomLeft.y - height).roundToInt()),
        dstSize = IntSize(width.roundToInt(), height.roundToInt()),
        filterQuality = androidx.compose.ui.graphics.FilterQuality.High,
    )
}

private const val PROP_PX = 4f
private val VASE_GAP = 4.dp

/** 꽃병 그림의 바닥선이 그림 아래에서 3dp 위라, 그만큼 내려 놓는다. */
private val VASE_FOOT = 3.dp
private val BEAD_TUCK = 2.dp
private val BEAD_FOOT = 3.5.dp
private val LEAF_TUCK = 4.dp
private val LEAF_FOOT = 5.dp

/** 다이어리 그림 가장자리 → 선반 오른쪽 끝, 그림 아래의 그림자 여백만큼 내려 판자에 닿게 한다. */
private val BOOK_END = 22.dp
private val BOOK_WIDTH = 116.dp
private val BOOK_SINK = 13.dp
