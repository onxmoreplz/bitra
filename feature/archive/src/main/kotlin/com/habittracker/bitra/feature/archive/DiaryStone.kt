package com.habittracker.bitra.feature.archive

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.translate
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
import com.habittracker.bitra.core.designsystem.component.Lamp
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.drawNightHalo
import com.habittracker.bitra.core.designsystem.component.lampLit
import com.habittracker.bitra.core.designsystem.component.litBy
import com.habittracker.bitra.core.model.DiaryVolume

/**
 * 맨 위의 다이어리 자리 (2026-12-27): 왼쪽 벽에 이름과 수를 적고, 오른쪽 벽에서 나온 돌에 지난해 다이어리를 세워 꽂는다.
 * 왼쪽부터 오래된 해 순이고 마지막 권은 큰 나무 구슬이 받친다. 아직 한 권도 없으면 구슬만 책을 기다린다.
 * 돌보다 책이 많으면 돌 위에서 옆으로 민다. 책등과 구슬 그림은 `scripts/main/render_props.py` 의 `spine`·`bookend` 다.
 */
@Composable
internal fun DiaryStone(
    row: DiaryRow,
    images: StoneImages,
    light: RoomLight,
    screenWidth: Dp,
    onOpen: (year: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val length = diaryStoneLength(row.diaries.size, screenWidth)
    val free = screenWidth - length
    Box(modifier = modifier.fillMaxWidth().height(BookRoom + BelowBooks)) {
        // 밤에는 책 곁에 등 하나가 켜져 책등과 돌의 결이 드러난다 (2026-12-28)
        Spacer(
            modifier = Modifier
                .matchParentSize()
                .drawBehind {
                    val books = (free + length / 2).toPx()
                    translate(left = books - size.width / 2f) {
                        drawNightHalo(BookRoom.toPx(), BookGlow.toPx(), light.darkness, BookRoom.toPx())
                    }
                }
                .lampLit(light) { Lamp(Offset((free + length / 2).toPx(), BookRoom.toPx()), StoneLamp.toPx()) }
                .stone(images.stone, free, BookRoom),
        )
        GroupHeading(
            title = stringResource(R.string.archive_books),
            detail = diaryDetail(row),
            modifier = Modifier
                .height(BookRoom - CaptionLift)
                .width(free - CaptionGap)
                .wrapContentHeight(Alignment.Bottom),
        )
        Row(
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier
                .offset(x = free)
                .width(length)
                .height(BookRoom - BookLift)
                .litBy(light, near = true)
                .horizontalScroll(rememberScrollState())
                .padding(start = FirstBook),
        ) {
            if (row.diaries.isEmpty()) Spacer(modifier = Modifier.width(WaitingGap))
            row.diaries.forEach { diary -> StandingBook(diary = diary, onClick = { onOpen(diary.year) }) }
            Bookend()
        }
    }
}

/** "3권 · 글 516편". 아직 꽂힌 권이 없으면 언제 꽂히는지 알린다. */
@Composable
private fun diaryDetail(row: DiaryRow): String {
    if (row.diaries.isEmpty()) return stringResource(R.string.archive_diaries_empty)
    val volumes = row.diaries.size
    val entries = row.diaries.sumOf { it.entries }
    return pluralStringResource(R.plurals.archive_diaries, volumes, volumes) + " · " +
        pluralStringResource(R.plurals.archive_diary_entries, entries, entries)
}

/** 돌의 길이. 보통은 화면의 절반이고, 권수가 늘면 글 자리를 남기고 [LongestStone] 까지 길어진다. */
internal fun diaryStoneLength(diaries: Int, screenWidth: Dp): Dp {
    val books = FirstBook + BookPitch * diaries + BookendWidth
    return maxOf(screenWidth / 2, minOf(books, screenWidth - CaptionRoom)).coerceAtMost(LongestStone)
}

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

/** 책을 렌더링한 크기보다 이만큼 줄여 꽂는다. */
private const val BOOK_SCALE = 0.78f

/** 돌 위에 책이 서는 자리와, 돌 앞 모서리 아래(돌 두께와 벽 그림자) 자리. */
internal val BookRoom = 135.dp
internal val BelowBooks = 96.dp

/** 돌 끝에서 첫 권까지. */
private val FirstBook = 16.dp
private val WaitingGap = 20.dp

/** 책 뒤 벽에 번지는 빛의 크기와, 돌에서 등이 닿는 거리. */
private val BookGlow = 150.dp
private val StoneLamp = 240.dp

private val CaptionLift = 5.dp
private val CaptionGap = 16.dp

/** 책이 많아도 왼쪽 벽에 남기는 글 자리. */
private val CaptionRoom = 140.dp

/** 책 바닥은 돌 앞 모서리보다 이만큼 안쪽(위)에 있다. */
private val BookLift = 4.dp

// 책등 그림 (78×188dp): 책등은 왼쪽에서 14dp, 바닥은 위에서 172dp. 책등 폭 25.4dp
private val SpineImageWidth = 78.dp * BOOK_SCALE
private val SpineImageHeight = 188.dp * BOOK_SCALE
private val SpineLeft = 14.dp * BOOK_SCALE
private val SpineBelow = 16.dp * BOOK_SCALE
private val BookPitch = 26.8.dp * BOOK_SCALE
private val BookHeight = 160.dp * BOOK_SCALE
private val PULLED = 6.dp
private const val PULL_MILLIS = 140

// 받침 구슬 그림 (88×64dp): 왼쪽 여백 6dp, 바닥은 위에서 50dp
private val BeadsImageWidth = 88.dp * BOOK_SCALE
private val BeadsImageHeight = 64.dp * BOOK_SCALE
private val BeadsLeft = 5.dp * BOOK_SCALE
private val BeadsBelow = 14.dp * BOOK_SCALE
private val BookendWidth = 64.dp * BOOK_SCALE
