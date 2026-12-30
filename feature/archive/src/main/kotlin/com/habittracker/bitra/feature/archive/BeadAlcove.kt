package com.habittracker.bitra.feature.archive

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.litBy
import com.habittracker.bitra.core.jarscene.rememberEventBeadImages

/**
 * 구슬 장식장으로 들어가는 벽감 (2026-12-30): 한 해의 서른 칸을 줄여 보이지 않고, 최근에 받은 구슬 네 알만 돌의 얕은 자리에 앉힌다.
 * 마지막 자리는 늘 비어 있다. 다음 구슬이 올 자리다. 누르면 장식장 앞에 선다([BeadCabinetPage]).
 */
@Composable
internal fun BeadAlcove(
    cabinet: BeadCabinet,
    light: RoomLight,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    /** 옆에 다이어리의 벽감이 나란히 서면 그 높이에 맞춘다. */
    height: Dp? = null,
) {
    val pictures = rememberSeats(light)
    val beads = rememberEventBeadImages()
    val latest = remember(cabinet.slots) { cabinet.latest(SEATED) }
    Column(
        modifier = modifier
            .clickable(
                interactionSource = null,
                indication = null,
                onClickLabel = stringResource(R.string.archive_beads_open),
                role = Role.Button,
                onClick = onOpen,
            )
            .semantics(mergeDescendants = true) {},
    ) {
        GroupHeading(
            title = stringResource(R.string.archive_beads),
            detail = stringResource(R.string.archive_beads_progress, cabinet.earnedCount, cabinet.slots.size),
        )
        BoxWithConstraints {
            val unit = maxWidth / SeatsWidth
            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(height ?: (SeatsHeight * unit))
                    .alcove(pictures, light, unit)
                    .litBy(light, near = true)
                    .drawBehind {
                        latest.forEachIndexed { index, slot ->
                            val bead = beads[slot.day.bead] ?: return@forEachIndexed
                            val side = (BeadSide * unit).toPx()
                            val seat = Offset(
                                x = (SeatFirst + SeatStep * index).toPx() * unit,
                                y = size.height - (SeatLift * unit).toPx(),
                            )
                            drawContact(seat, side)
                            drawArt(bead.image, Offset(seat.x - side / 2, seat.y - side * bead.foot), side)
                        }
                    },
            )
        }
    }
}

/** 구슬이 돌에 닿은 자리의 그늘. 해를 따라 오른쪽으로 조금 눕는다. */
private fun DrawScope.drawContact(seat: Offset, side: Float) {
    val radius = side * CONTACT_RADIUS
    val centre = seat + Offset(side * CONTACT_LEAN, -side * CONTACT_RISE)
    scale(scaleX = 1f, scaleY = CONTACT_FLAT, pivot = centre) {
        drawCircle(Brush.radialGradient(ContactShade, centre, radius), radius, centre)
    }
}

/** 돌에 앉히는 구슬의 수. 자리는 하나 더 있다. */
private const val SEATED = 4

// 구슬의 벽감 (열린 자리 364×104dp). 자리는 화면 왼쪽에서 62dp 부터 72dp 마다이고 원근만큼 가운데로 모인다
private val SeatsWidth = 364.dp
private val SeatsHeight = 104.dp
private val SeatFirst = 40.9.dp
private val SeatStep = 70.6.dp
private val SeatLift = 4.dp
private val BeadSide = 46.dp

private val ContactShade = listOf(Color(0x7A2B2018), Color(0x3D2B2018), Color.Transparent)
private const val CONTACT_RADIUS = 0.46f
private const val CONTACT_LEAN = 0.05f
private const val CONTACT_FLAT = 0.26f
private const val CONTACT_RISE = 0.065f
