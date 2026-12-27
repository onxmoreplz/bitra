package com.habittracker.bitra.feature.archive

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.DiaryCover
import com.habittracker.bitra.core.model.DiaryVolume

/**
 * 지난해 다이어리를 세워 꽂은 돌 (2026-12-27, 오크 책꽂이를 바꿈). 왼쪽 벽에서 나온 긴 돌 위에 왼쪽부터 오래된 해 순으로 서고,
 * 마지막 권은 큰 나무 구슬이 받친다. 책등과 구슬 그림은 `scripts/main/render_props.py` 의 `spine`·`bookend` 다.
 */
@Composable
internal fun DiaryStone(
    row: DiaryRow,
    images: StoneImages,
    onOpen: (year: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth().height(BookRoom + BelowBooks)) {
        val free = minOf(maxWidth - StoneEnd, LongStone)
        Box(modifier = Modifier.fillMaxSize().stone(images, StoneSide.Left, free = free, edge = BookRoom))
        Row(
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier.padding(start = SIDE_PADDING).height(BookRoom - BookLift),
        ) {
            row.diaries.forEach { diary -> StandingBook(diary = diary, onClick = { onOpen(diary.year) }) }
            Bookend()
        }
    }
}

/** 아직 꽂힌 권이 없을 때: 책을 기다리는 구슬과 그 옆 벽의 안내. */
@Composable
internal fun WaitingDiaryStone(images: StoneImages, modifier: Modifier = Modifier) {
    OnStone(
        side = StoneSide.Left,
        images = images,
        above = WaitingRoom,
        modifier = modifier,
        standing = {
            val top = ShadowEdge - BookLift - BookHeight
            Box(modifier = Modifier.offset(x = ShadowCentre - BookendWidth / 2, y = top)) { Bookend() }
        },
    ) {
        WallNote(text = stringResource(R.string.archive_diaries_empty))
    }
}

/** 돌 하나에 꽂히는 권수. 나머지 자리에는 받침 구슬이 선다. */
internal fun booksPerStone(screenWidth: Dp): Int =
    ((minOf(screenWidth - StoneEnd, LongStone) - SIDE_PADDING - BookendWidth) / BookPitch).toInt().coerceAtLeast(1)

/** 세워 꽂은 한 권. 누르는 동안 살짝 뽑혀 올라온다. */
@Composable
private fun StandingBook(diary: DiaryVolume, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pulled by animateDpAsState(if (pressed) PULLED else 0.dp, tween(PULL_MILLIS), label = "pulled")
    val description = stringResource(R.string.archive_diary_year, diary.year) + ", " +
        pluralStringResource(R.plurals.archive_diary_entries, diary.entries, diary.entries)
    Box(
        contentAlignment = Alignment.BottomStart,
        modifier = Modifier
            .size(width = BookPitch, height = BookHeight)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClickLabel = stringResource(R.string.archive_diary_open),
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = description },
    ) {
        // 그림에는 둘레 그림자까지 들어 있어 칸보다 넓다. 다음 권이 그 위에 겹쳐 그려진다
        Image(
            painter = painterResource(spineArt(diary.year)),
            contentDescription = null,
            modifier = Modifier
                .wrapContentSize(Alignment.BottomStart, unbounded = true)
                .offset { IntOffset(-SpineLeft.roundToPx(), (SpineBelow - pulled).roundToPx()) }
                .size(SpineImageWidth, SpineImageHeight),
        )
    }
}

@Composable
private fun Bookend() {
    Box(contentAlignment = Alignment.BottomStart, modifier = Modifier.size(width = BookendWidth, height = BookHeight)) {
        Image(
            painter = painterResource(R.drawable.book_rack_beads),
            contentDescription = null,
            modifier = Modifier
                .wrapContentSize(Alignment.BottomStart, unbounded = true)
                .offset(x = -BeadsLeft, y = BeadsBelow)
                .size(BeadsImageWidth, BeadsImageHeight),
        )
    }
}

/** 해마다의 책등 그림. 표지([DiaryCover])와 같은 책을 세워 찍은 것이다. */
@DrawableRes
private fun spineArt(year: Int): Int = when (DiaryCover.of(year)) {
    DiaryCover.Walnut -> R.drawable.diary_spine_2026
    DiaryCover.Terracotta -> R.drawable.diary_spine_2027
    DiaryCover.Olive -> R.drawable.diary_spine_2028
    DiaryCover.Ink -> R.drawable.diary_spine_2029
    DiaryCover.Flax -> R.drawable.diary_spine_2030
    DiaryCover.Burgundy -> R.drawable.diary_spine_2031
    DiaryCover.Teal -> R.drawable.diary_spine_2032
    DiaryCover.Mustard -> R.drawable.diary_spine_2033
    DiaryCover.Charcoal -> R.drawable.diary_spine_2034
    DiaryCover.Rose -> R.drawable.diary_spine_2035
    DiaryCover.Sage -> R.drawable.diary_spine_2036
    DiaryCover.Plain -> R.drawable.diary_spine_plain
}

/** 돌 위에 책이 서는 자리와, 돌 앞 모서리 아래 자리. */
private val BookRoom = 180.dp
private val BelowBooks = 96.dp
private val WaitingRoom = 96.dp

/** 돌은 화면 오른쪽에서 이만큼 앞서 끝난다. 돌 그림의 길이([LongStone])보다 넓은 화면에서는 더 일찍 끝난다. */
private val StoneEnd = 56.dp
private val LongStone = 398.dp

/** 책 바닥은 돌 앞 모서리보다 이만큼 안쪽(위)에 있다. */
private val BookLift = 5.dp

// 책등 그림 (78×188dp): 책등은 왼쪽에서 14dp, 바닥은 위에서 172dp. 책등 폭 25.4dp
private val SpineImageWidth = 78.dp
private val SpineImageHeight = 188.dp
private val SpineLeft = 14.dp
private val SpineBelow = 16.dp
private val BookPitch = 26.8.dp
private val BookHeight = 160.dp
private val PULLED = 7.dp
private const val PULL_MILLIS = 140

// 받침 구슬 그림 (88×64dp): 왼쪽 여백 6dp, 바닥은 위에서 50dp
private val BeadsImageWidth = 88.dp
private val BeadsImageHeight = 64.dp
private val BeadsLeft = 5.dp
private val BeadsBelow = 14.dp
private val BookendWidth = 64.dp
