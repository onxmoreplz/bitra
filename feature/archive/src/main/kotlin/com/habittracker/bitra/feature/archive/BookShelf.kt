package com.habittracker.bitra.feature.archive

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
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
 * 다이어리를 세우는 밝은 오크 선반 (2027-01-02 사용자 시안). 지난 다이어리를 꽂고 마지막 권은 나무 구슬이 받치며,
 * 오른쪽 끝에 놋 토막을 둔다. 꽂힌 것이 적으면 짧고 늘면 길어지며, 벽 폭을 넘으면 옆으로 민다. 아직 없으면
 * 벽 폭을 다 쓰는 긴 선반 위에 글을 적는다. 책의 바닥이 이 상자의 아래 끝이고 판자와 그림자는 그 아래로 넘친다.
 * 그림은 `scripts/main/render_oak_case.py` 의 `shelf`·`brass` 와 `render_props.py` 의 `spine`·`bookend` 다.
 */
@Composable
internal fun BookShelf(
    row: DiaryRow,
    light: RoomLight,
    plan: CasePlan,
    onOpen: (book: DiaryHalf) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isEmpty = row.diaries.isEmpty()
    val plank = ImageBitmap.imageResource(R.drawable.archive_shelf)
    val brass = ImageBitmap.imageResource(R.drawable.archive_brass)
    val unit = plan.unit
    val filled = (FIRST_BOOK + DIARY_WIDTH * row.diaries.size + BeadsRoom.value * SPINE_SCALE + BRASS_ROOM).dp * unit
    val length = if (isEmpty) plan.width else filled.coerceIn(ShortShelf * unit, plan.width)
    val lamp = Modifier.lampLit(light, bleed = ShelfShadow) {
        Lamp(Offset(size.width * LAMP_AT, size.height), ShelfLamp.toPx())
    }
    Box(modifier = modifier.size(length, BookRoom * unit)) {
        Spacer(
            modifier = Modifier
                .matchParentSize()
                .drawBehind { drawNightHalo(size.height, size.height * BOOK_GLOW, light.darkness) }
                .then(lamp)
                .shelfArt(plank, brass, unit),
        )
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .width(length - BRASS_ROOM.dp * unit)
                .litBy(light, near = true)
                .horizontalScroll(rememberScrollState())
                .padding(start = FIRST_BOOK.dp * unit),
        ) {
            row.diaries.forEachIndexed { index, diary ->
                DiaryBook(diary, unit, isLast = index == row.diaries.lastIndex, onClick = { onOpen(diary.half) })
            }
            if (isEmpty) Bookend(unit)
        }
        if (isEmpty) EmptyShelfText(unit = unit, modifier = Modifier.align(Alignment.BottomCenter))
    }
}

/** 아직 꽂힌 다이어리가 없을 때 빈 선반 위에 적는 두 줄. */
@Composable
private fun EmptyShelfText(unit: Float, modifier: Modifier = Modifier) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.padding(bottom = EmptyAbove * unit).semantics(mergeDescendants = true) {},
    ) {
        Text(
            text = stringResource(R.string.archive_diaries_empty),
            style = MaterialTheme.typography.titleMedium.copy(fontSize = EmptyText, lineHeight = EmptyLine),
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.archive_diaries_empty_sub),
            style = MaterialTheme.typography.bodySmall.copy(fontSize = EmptySubText, lineHeight = EmptyLine),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/** 판자의 왼쪽 끝을 이 상자의 왼쪽에, 앞 윗모서리를 책의 바닥 조금 아래에 맞춘다. 길이는 가운데 토막만 늘여 맞춘다. */
private fun Modifier.shelfArt(plank: ImageBitmap, brass: ImageBitmap, unit: Float): Modifier = drawBehind {
    val dp = (1.dp * unit).toPx()
    val front = size.height + BookLift.toPx() * unit
    val top = front - ShelfAbove.value * dp
    drawSliced(
        image = plank,
        art = ShelfArt,
        place = Rect(-ShelfBefore.value * dp, top, size.width + ShelfAfter.value * dp, top + ShelfTall.value * dp),
        unit = dp,
    )
    drawArt(
        image = brass,
        topLeft = Offset(size.width - (BrassFromEnd + BrassLeft.value) * dp, front - BrassAbove.value * dp),
        width = BrassWidth.value * dp,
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

private val EmptyText = 13.textDp
private val EmptySubText = 11.textDp
private val EmptyLine = 19.textDp

/** 선반의 밑에서 글을 띄우는 높이. */
private val EmptyAbove = 18.dp

/** 책이 서는 자리의 높이와, 선반 왼쪽 끝에서 책까지의 거리, 놋 토막이 앉는 오른쪽 끝 자리 (그림 dp). */
internal val BookRoom = 76.dp
private const val FIRST_BOOK = 14f
private const val BRASS_ROOM = 62f
private val ShortShelf = 168.dp

/** 책은 판자의 앞 모서리보다 이만큼 안쪽(위)에 선다. */
private val BookLift = 2.dp

// 선반 그림 (254×110dp): 판자는 왼쪽 14dp 에서 214dp 까지, 앞 윗모서리는 위에서 30dp
private val ShelfBefore = 14.dp
private val ShelfAfter = 40.dp
private val ShelfAbove = 30.dp
private val ShelfTall = 110.dp
private val ShelfShadow = 80.dp
private val ShelfArt = SlicedArt(254f, Rect(0f, 0f, 254f, 110f), Rect(38f, 0f, 64f, 0f))

// 놋 그림 (74×38dp): 두 놋 토막 사이가 왼쪽에서 44dp, 판자의 앞 모서리가 위에서 26dp
private val BrassWidth = 74.dp
private val BrassLeft = 44.dp
private val BrassAbove = 26.dp
private const val BrassFromEnd = 30f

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

/** 선반의 등이 선 자리(길이의 비율), 닿는 거리, 뒤의 벽에 번지는 크기. */
private const val LAMP_AT = 0.5f
private val ShelfLamp = 170.dp
private const val BOOK_GLOW = 1.4f
