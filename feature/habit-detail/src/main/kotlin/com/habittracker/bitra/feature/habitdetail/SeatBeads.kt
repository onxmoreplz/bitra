package com.habittracker.bitra.feature.habitdetail

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.litBy
import com.habittracker.bitra.core.jarscene.LooseBeads
import com.habittracker.bitra.core.jarscene.LoosePile

/**
 * 오늘 더 담을 구슬 (2026-12-28, 도자 접시를 바꿈): 돌에 얕게 파인 자리에 앉아 있다. 담을 때마다 한 알씩 비고, 되돌리면 돌아온다.
 * 남은 구슬은 자리를 옮기지 않는다.
 * 다 담으면 빈자리만 남는다. 구슬을 눌러도 "구슬 담기" 버튼과 같다. 크기는 병 안의 구슬과 같다.
 */
@Composable
internal fun SeatBeads(
    state: HabitDetailState,
    beadDiameter: Dp,
    light: RoomLight,
    onDrop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val left = state.seatColors.size
    val label = if (left > 0) {
        pluralStringResource(R.plurals.habit_detail_left_today, left, left)
    } else {
        stringResource(R.string.habit_detail_done_today)
    }
    LooseBeads(
        pile = LoosePile(state.seatColors, places = state.dailyLimit, events = state.seatEventBeads),
        beadDiameter = beadDiameter,
        floor = SEAT_FLOOR_FRACTION,
        modifier = modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = state.canDropBead,
                onClickLabel = stringResource(R.string.habit_detail_drop),
                role = Role.Button,
                onClick = onDrop,
            )
            .semantics { contentDescription = label }
            .litBy(light, near = true),
    )
}

/** 구슬 자리의 크기. 열 알이 두 층으로 쌓여도 오른쪽으로 눕는 그림자까지 들어가고, 한 알만 남아도 손가락으로 누를 만하다. */
internal fun seatSize(beadDiameter: Dp) = DpSize(width = beadDiameter * SEAT_WIDTH, height = beadDiameter * SEAT_HEIGHT)

/** 방금 담은 구슬의 글줄이 돌에 놓인 구슬 더미를 비켜 올라가는 높이. 더미의 높이는 하루 한도로 정한다. */
internal fun calloutClearance(dailyLimit: Int, beadDiameter: Dp): Dp =
    beadDiameter * (if (dailyLimit > FLOOR_BEADS) TWO_LAYERS else 1f) + CalloutGap

/** 구슬 바닥이 닿는 줄: 자리의 위에서 잰 비율. */
internal const val SEAT_FLOOR_FRACTION = 0.86f

/** 자리의 폭과 높이 (구슬 지름의 배수). */
private const val SEAT_WIDTH = 4.4f
private const val SEAT_HEIGHT = 3f

/** 돌에 나란히 놓이는 수. 넘으면 그 위에 한 층 더 얹힌다. */
private const val FLOOR_BEADS = 7
private const val TWO_LAYERS = 1.82f
private val CalloutGap = 18.dp
