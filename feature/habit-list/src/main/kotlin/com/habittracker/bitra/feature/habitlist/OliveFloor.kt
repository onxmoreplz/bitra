package com.habittracker.bitra.feature.habitlist

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.OliveStages
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.drawOliveStage
import com.habittracker.bitra.core.designsystem.component.drawOliveStageContactShadow
import com.habittracker.bitra.core.designsystem.component.drawOliveWallShadow
import com.habittracker.bitra.core.designsystem.component.litBy
import com.habittracker.bitra.core.designsystem.component.rememberOliveStage
import com.habittracker.bitra.core.designsystem.component.rememberOliveWallShadow

/**
 * 바닥에 선 나무의 화면 키. 그림 표의 키(최대 543dp)를 그대로 쓰면 장(약 150dp)의 세 배가 넘어 방처럼 보이지 않아,
 * 실내 화분과 장의 비율에 맞게 [FLOOR_TREE_MIN]..[FLOOR_TREE_MAX] 로 눌러 옮긴다. 단계가 오르면 키는 계속 커진다.
 * 첫 단계의 묘목도 바닥에 선다 (2026-12-22, 전에는 3단계까지 맨 위 선반에 있었다).
 */
internal fun oliveFloorHeight(stage: Int): Dp {
    val first = OliveStages.heightDp(0)
    val last = OliveStages.heightDp(OliveStages.COUNT - 1)
    val progress = ((OliveStages.heightDp(stage) - first) / (last - first)).coerceIn(0f, 1f)
    return FLOOR_TREE_MIN + (FLOOR_TREE_MAX - FLOOR_TREE_MIN) * progress
}

/** 이 단계의 나무가 서려면 마루 위로 필요한 벽 높이. */
internal fun oliveWallNeeded(stage: Int): Dp = oliveFloorHeight(stage) - POT_DEPTH + HEAD_ROOM

/**
 * 보관함 왼쪽 앞 마루에 선 올리브나무. 벽 모서리([floorTop])보다 [POT_DEPTH] 앞쪽 마루에 서고,
 * 창(왼쪽 위)에서 들어온 빛에 맞춰 마루에 오른쪽으로 그림자를 드리운다. 벽 그림자는 [OliveWallShadow] 가 따로 그린다.
 */
@Composable
internal fun OliveFloor(
    stage: Int,
    floorTop: Dp,
    light: RoomLight,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val plant = rememberOliveStage(stage)
    val description = oliveDescription(stage)
    val tree = oliveFloorHeight(stage)
    val width = tree * (plant.width.toFloat() / plant.height)
    Canvas(
        modifier = modifier
            .offset(x = SIDE_MARGIN, y = floorTop + POT_DEPTH - tree)
            .width(width)
            .height(tree)
            .oliveTappable(
                key = stage,
                description = description,
                bounds = { size -> Rect(0f, 0f, size.width.toFloat(), size.height.toFloat()) },
                onOpen = onOpen,
            )
            .litBy(light),
    ) {
        // 그림 표의 크기로 그린 뒤 바닥 가운데를 기준으로 줄인다
        val shrink = tree / OliveStages.heightDp(stage).dp
        val base = Offset(size.width / 2f, size.height)
        scale(shrink, pivot = base) {
            drawFloorShadow(base, OliveStages.potWidthDp(stage).dp.toPx())
            drawOliveStageContactShadow(base, stage)
            drawOliveStage(plant, base, stage)
        }
    }
}

/** 바닥에 선 나무가 벽에 드리우는 그림자. 보관함과 그 위 알약보다 먼저 깔아 그 뒤로 지나가게 한다 (2026-12-22). */
@Composable
internal fun OliveWallShadow(stage: Int, floorTop: Dp, light: RoomLight, modifier: Modifier = Modifier) {
    val plant = rememberOliveStage(stage)
    val shadow = rememberOliveWallShadow(plant)
    val tree = oliveFloorHeight(stage)
    Canvas(
        modifier = modifier
            .offset(x = SIDE_MARGIN, y = floorTop + POT_DEPTH - tree)
            .width(tree * (plant.width.toFloat() / plant.height))
            .height(tree),
    ) {
        val base = Offset(size.width / 2f, size.height)
        val wallLine = size.height - POT_DEPTH.toPx()
        clipRect(left = 0f, top = -size.height, right = size.width * 2f, bottom = wallLine) {
            scale(tree / OliveStages.heightDp(stage).dp, pivot = base) {
                drawOliveWallShadow(shadow, plant, base, stage, light.sun)
            }
        }
    }
}

/** 화분에서 오른쪽 뒤로 길게 눕는 부드러운 바닥 그림자. */
internal fun DrawScope.drawFloorShadow(base: Offset, potWidth: Float) {
    val size = Size(potWidth * SHADOW_LENGTH, potWidth * SHADOW_THICKNESS)
    val topLeft = Offset(base.x - potWidth * SHADOW_START, base.y - size.height * SHADOW_RISE)
    drawOval(
        brush = Brush.horizontalGradient(
            listOf(FloorShadow, Color.Transparent),
            startX = topLeft.x,
            endX = topLeft.x + size.width,
        ),
        topLeft = topLeft,
        size = size,
    )
}

private val FLOOR_TREE_MIN = 156.dp
private val FLOOR_TREE_MAX = 300.dp

/** 벽과 마루가 만나는 줄에서 화분 바닥까지. 장 다리(약 14dp)보다 앞이라 나무가 장 앞에 선다. */
private val POT_DEPTH = 26.dp
private val HEAD_ROOM = 16.dp

/** 화면 왼쪽 끝에서 나무까지. 22dp 였을 때 다 자란 나무의 잎이 보관함에 걸렸다 (2026-12-31 사용자 지적). */
private val SIDE_MARGIN = 6.dp
private const val SHADOW_LENGTH = 1.5f
private const val SHADOW_THICKNESS = 0.3f
private const val SHADOW_START = 0.45f
private const val SHADOW_RISE = 0.7f
private val FloorShadow = Color(0x40000000)
