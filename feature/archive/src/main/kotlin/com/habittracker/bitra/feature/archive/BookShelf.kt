package com.habittracker.bitra.feature.archive

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.Lamp
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.component.diaryHalfName
import com.habittracker.bitra.core.designsystem.component.diarySpineArt
import com.habittracker.bitra.core.designsystem.component.drawNightHalo
import com.habittracker.bitra.core.designsystem.component.lampLit
import com.habittracker.bitra.core.designsystem.component.litBy
import com.habittracker.bitra.core.designsystem.theme.textDp
import com.habittracker.bitra.core.model.DiaryHalf
import com.habittracker.bitra.core.model.DiaryVolume

/**
 * 왼쪽 벽 끝에서 나온 책 선반 (2026-12-30 사용자 시안). 지난 다이어리를 세워 꽂고, 마지막 권은
 * 나무 구슬이 받친다 (2027-01-01 사용자 요청, 황동 난간을 뺌). 실제로 있는 다이어리만 꽂고, 아직 없으면 구슬만 책을 기다린다.
 * 다이어리가 선반보다 많으면 옆으로 민다.
 * 책의 바닥이 이 상자의 아래 끝이고 판자와 그림자는 그 아래로 넘친다.
 * 그림은 `scripts/main/render_archive_room.py` 의 `shelf` 와 `render_props.py` 의 `spine`·`bookend` 다.
 */
@Composable
internal fun BookShelf(
    row: DiaryRow,
    light: RoomLight,
    plan: WallPlan,
    onOpen: (book: DiaryHalf) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isEmpty = row.diaries.isEmpty()
    val plank = ImageBitmap.imageResource(R.drawable.archive_shelf)
    val unit = plan.unit
    val length = plan.shelfLength
    val lamp = Modifier.lampLit(light, bleed = ShelfShadow) {
        Lamp(Offset((length * LAMP_AT).toPx(), size.height), ShelfLamp.toPx())
    }
    Box(modifier = modifier.size(length, BookRoom * unit)) {
        Spacer(
            modifier = Modifier
                .matchParentSize()
                .drawBehind {
                    translate(left = (length * LAMP_AT).toPx() - size.width / 2f) {
                        drawNightHalo(size.height, size.height * BOOK_GLOW, light.darkness)
                    }
                }
                .then(lamp)
                .shelfArt(plank, unit),
        )
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .width(length)
                .litBy(light, near = true)
                .horizontalScroll(rememberScrollState())
                .padding(start = FIRST_BOOK.dp * unit, end = LAST_BOOK.dp * unit),
        ) {
            row.diaries.forEachIndexed { index, diary ->
                DiaryBook(diary, unit, isLast = index == row.diaries.lastIndex, onClick = { onOpen(diary.half) })
            }
            if (isEmpty) Bookend(unit)
        }
        if (isEmpty) EmptyShelfText(unit = unit, modifier = Modifier.align(Alignment.BottomStart))
    }
}

/** 아직 꽂힌 다이어리가 없을 때 빈 선반 위에 적는 글. */
@Composable
private fun EmptyShelfText(unit: Float, modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.archive_diaries_empty),
        style = MaterialTheme.typography.bodySmall.copy(fontSize = EmptyText, lineHeight = EmptyLine),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(start = RoomSide, bottom = EmptyAbove * unit),
    )
}

/** 선반 그림은 오른쪽 끝을 이 상자의 오른쪽 아래에 맞춘다. 남는 왼쪽은 화면 밖이다. */
private fun Modifier.shelfArt(image: ImageBitmap, unit: Float): Modifier = drawBehind {
    drawArt(
        image = image,
        topLeft = Offset(size.width - (ShelfOrigin * unit).toPx(), size.height + (BookLift - ShelfAbove * unit).toPx()),
        width = (ShelfWidth * unit).toPx(),
    )
}

/** 지난 다이어리 한 권. 책등이 얇아, 마지막 권([isLast])은 곁의 받침 구슬을 눌러도 열린다. 누르는 동안 살짝 뽑혀 올라온다. */
@Composable
private fun DiaryBook(diary: DiaryVolume, unit: Float, isLast: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pulled by animateDpAsState(if (pressed) PULLED else 0.dp, tween(PULL_MILLIS), label = "pulled")
    val spine = ImageBitmap.imageResource(diarySpineArt(diary.half))
    val description = diaryHalfName(diary.half) + ", " +
        pluralStringResource(R.plurals.archive_diary_entries, diary.entries, diary.entries)
    Row(
        modifier = Modifier
            .fillMaxHeight()
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClickLabel = stringResource(R.string.archive_diary_open),
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = description },
    ) {
        val scale = SPINE_SCALE * unit
        Spacer(
            modifier = Modifier.fillMaxHeight().width(DIARY_WIDTH.dp * unit).drawBehind {
                val foot = Offset(-(SpineLeft * scale).toPx(), size.height - (SpineFoot * scale + pulled).toPx())
                drawArt(spine, foot, (SpineWidth * scale).toPx())
            },
        )
        if (isLast) Bookend(unit)
    }
}

/** 책이 넘어지지 않게 받치는 큰 나무 구슬과 작은 흰 구슬. */
@Composable
private fun Bookend(unit: Float) {
    val beads = ImageBitmap.imageResource(R.drawable.book_rack_beads)
    val scale = SPINE_SCALE * unit
    Spacer(
        modifier = Modifier.fillMaxHeight().width(BeadsRoom * scale).drawBehind {
            val corner = Offset(-(BeadsLeft * scale).toPx(), size.height - (BeadsFoot * scale).toPx())
            drawArt(beads, corner, (BeadsWidth * scale).toPx())
        },
    )
}

private val EmptyText = 12.textDp
private val EmptyLine = 18.textDp

/** 받침 구슬 위로 글을 띄우는 높이. */
private val EmptyAbove = 30.dp

/** 책이 서는 자리의 높이와, 선반 양 끝에서 책까지의 거리 (그림 dp). */
internal val BookRoom = 76.dp
private const val FIRST_BOOK = 20f
private const val LAST_BOOK = 24f

/** 책은 돌아 나온 판자의 앞 모서리보다 이만큼 안쪽에 선다. */
private val BookLift = 1.5.dp

// 선반 그림 (415×200dp): 판자의 오른쪽 끝은 왼쪽에서 345dp, 앞 윗모서리는 위에서 100dp
private val ShelfWidth = 415.dp
private val ShelfOrigin = 345.dp
private val ShelfAbove = 100.dp
private val ShelfShadow = 110.dp

/** 다이어리 한 권의 폭. */
private const val DIARY_WIDTH = 13.4f

// 다이어리 책등 그림 (78×188dp): 책등은 왼쪽에서 14dp, 바닥은 위에서 172dp. 책등 폭 25.4dp
private const val SPINE_SCALE = 0.5f
private val SpineWidth = 78.dp
private val SpineLeft = 14.dp
private val SpineFoot = 172.dp

// 받침 구슬 그림 (88×64dp): 왼쪽 여백 5dp, 바닥은 위에서 50dp
private val BeadsWidth = 88.dp
private val BeadsLeft = 5.dp
private val BeadsFoot = 50.dp
private val BeadsRoom = 64.dp

private val PULLED = 5.dp
private const val PULL_MILLIS = 140

/** 책 가운데의 등이 선 자리(선반 길이의 비율), 닿는 거리, 뒤의 벽에 번지는 크기. */
private const val LAMP_AT = 0.5f
private val ShelfLamp = 170.dp
private const val BOOK_GLOW = 1.4f
