package com.habittracker.bitra.feature.habitdetail

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.inkSoft
import com.habittracker.bitra.core.designsystem.component.litBy
import com.habittracker.bitra.core.jarscene.LooseBeads
import com.habittracker.bitra.core.jarscene.LoosePile

/**
 * 오늘 더 담을 구슬이 놓인 도자 접시 (2026-12-23 시안 A "콘솔"). 담을 때마다 한 알씩 비고, 되돌리면 돌아온다.
 * 접시를 눌러도 "구슬 담기" 버튼과 같다. 구슬은 옆의 병 안 구슬과 같은 크기([beadDiameter])다.
 */
@Composable
internal fun TodayDish(
    state: HabitDetailState,
    beadDiameter: Dp,
    light: RoomLight,
    onDrop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val left = state.dishColors.size
    val dish = DishSize(beadDiameter, state.dailyLimit)
    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            enabled = state.canDropBead,
            onClickLabel = stringResource(R.string.habit_detail_drop),
            role = Role.Button,
            onClick = onDrop,
        ),
    ) {
        DishImage(R.drawable.detail_dish, Modifier.requiredSize(dish.art).litBy(light, near = true))
        // 접시 그림보다 높이 쌓이므로 글줄까지의 자리를 다 쓴다 (층을 따로 두어 상자 밖은 잘린다)
        LooseBeads(
            pile = LoosePile(state.dishColors),
            beadDiameter = beadDiameter,
            floor = dish.beadFloor,
            modifier = Modifier.size(dish.touch).litBy(light, near = true),
        )
        DishImage(R.drawable.detail_dish_front, Modifier.requiredSize(dish.art).litBy(light, near = true))
        Text(
            text = if (left > 0) {
                pluralStringResource(R.plurals.habit_detail_dish_left, left, left)
            } else {
                stringResource(R.string.habit_detail_dish_empty)
            },
            style = MaterialTheme.typography.bodySmall,
            color = light.inkSoft(DishInk),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(bottom = dish.labelBottom).width(DishLabelWidth),
        )
    }
}

@Composable
private fun DishImage(image: Int, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(image),
        contentDescription = null,
        contentScale = ContentScale.FillBounds,
        modifier = modifier,
    )
}

/** 구슬 크기와 하루 최대 구슬 수에 맞춘 접시 치수. 접시 크기는 오늘 남은 수가 아니라 한도로 정해 담는 동안 바뀌지 않는다. */
internal class DishSize(beadDiameter: Dp, limit: Int) {
    private val scale = beadDiameter * when {
        limit <= FEW -> FEW_WIDTH
        limit <= SOME -> SOME_WIDTH
        else -> MANY_WIDTH
    } / DishWidth

    /** 접시가 차지하는 자리. */
    private val image = DpSize(DishRoomWidth * scale, DishImageHeight * scale)

    /** 그림 크기. 오른쪽으로 눕는 그림자가 끊기지 않게 자리보다 넓고, 넘친 만큼은 자리 밖에 그린다 (2026-12-27). */
    val art = DpSize(DishImageWidth * scale, DishImageHeight * scale)

    /** 접시 가운데가 놓이는 줄에서 그림 아래 끝까지. */
    val belowCenter: Dp = image.height * (1f - DISH_CENTER)

    /** 글줄 아래 끝: 가장 높이 쌓인 구슬 위로 조금 띄운다. */
    val labelBottom: Dp = image.height * (1f - DISH_FLOOR) +
        beadDiameter * (if (limit > FLOOR_BEADS) TWO_LAYERS else 1f) + 8.dp

    /** 누르는 자리의 크기 (글줄까지). */
    val touch = DpSize(image.width.coerceAtLeast(DishLabelWidth), labelBottom + 36.dp)

    /** 구슬이 닿는 접시 바닥: [touch] 상자의 위에서 잰 비율. */
    val beadFloor: Float = 1f - image.height * (1f - DISH_FLOOR) / touch.height

    private companion object {
        const val FEW = 3
        const val SOME = 5
        const val FEW_WIDTH = 3.3f
        const val SOME_WIDTH = 4f
        const val MANY_WIDTH = 4.6f

        /** 접시 바닥에 나란히 놓이는 수. 넘으면 그 위에 한 층 더 얹힌다. */
        const val FLOOR_BEADS = 7
        const val TWO_LAYERS = 1.82f

        /** 그림(190×50dp)에서 접시만의 폭과, 접시 한가운데의 높이. */
        val DishWidth = 110.dp
        val DishRoomWidth = 150.dp
        val DishImageWidth = 190.dp
        val DishImageHeight = 50.dp
        const val DISH_CENTER = 0.628f
    }
}

/** 구슬이 닿는 접시 바닥이 그림에서 차지하는 높이. */
private const val DISH_FLOOR = 0.528f
private val DishLabelWidth = 124.dp
private val DishInk = Color(0xFF5A5047)
