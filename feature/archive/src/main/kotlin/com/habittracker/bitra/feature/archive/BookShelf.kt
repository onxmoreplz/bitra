package com.habittracker.bitra.feature.archive

import androidx.annotation.DrawableRes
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.DiaryCover
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.litBy
import com.habittracker.bitra.core.model.DiaryVolume

/**
 * 지난해 다이어리를 오래된 해부터 세워 꽂은 벽감. 다른 것은 두지 않는다: 남은 자리가 앞으로 채워질 자리다.
 * 벽감보다 많으면 옆으로 민다. 책등 그림은 `scripts/main/render_props.py` 의 `spine` 이다.
 */
@Composable
internal fun DiaryAlcove(
    row: DiaryRow,
    alcove: AlcovePictures,
    light: RoomLight,
    onOpen: (year: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        GroupHeading(title = stringResource(R.string.archive_books), detail = diaryDetail(row))
        if (row.diaries.isEmpty()) {
            EmptyAlcove(stringResource(R.string.archive_diaries_empty), alcove, light, GroupHeight)
        } else {
            Box(modifier = Modifier.fillMaxWidth().height(GroupHeight).alcove(alcove, light)) {
                Books(row = row, light = light, onOpen = onOpen)
            }
        }
    }
}

@Composable
private fun Books(row: DiaryRow, light: RoomLight, onOpen: (year: Int) -> Unit) {
    val shadow = ImageBitmap.imageResource(R.drawable.archive_book_shadow)
    Row(
        modifier = Modifier
            // 폭을 다 써야 책의 그림자가 마지막 책 옆에서 잘리지 않는다
            .fillMaxSize()
            .horizontalScroll(rememberScrollState())
            .drawBehind {
                val unit = 1.dp.toPx()
                val left = BooksStart.toPx()
                val right = left + BookWidth.toPx() * row.diaries.size
                val foot = size.height + SHADOW_BELOW * unit
                val top = foot - SHADOW_HEIGHT * unit
                val place = Rect(left - SHADOW_LEFT * unit, top, right + SHADOW_RIGHT * unit, foot)
                drawSliced(shadow, BookShadow, place, unit, SliceTone(alpha = 1f - NIGHT_FADE * light.darkness))
            },
    ) {
        row.diaries.forEachIndexed { index, diary ->
            DiaryBook(
                diary = diary,
                light = light,
                onClick = { onOpen(diary.year) },
                before = if (index == 0) BooksStart else 0.dp,
                after = if (index == row.diaries.lastIndex) BooksEnd else 0.dp,
            )
        }
    }
}

/** "3권 · 글 516편". 아직 꽂힌 권이 없으면 적지 않는다. */
@Composable
private fun diaryDetail(row: DiaryRow): String? {
    if (row.diaries.isEmpty()) return null
    val volumes = row.diaries.size
    val entries = row.diaries.sumOf { it.entries }
    return pluralStringResource(R.plurals.archive_diaries, volumes, volumes) + " · " +
        pluralStringResource(R.plurals.archive_diary_entries, entries, entries)
}

/** 다이어리 한 권. 누르는 동안 살짝 뽑혀 올라온다. 책등이 얇아 양 끝 책은 옆의 빈 자리([before], [after])를 눌러도 열린다. */
@Composable
private fun DiaryBook(diary: DiaryVolume, light: RoomLight, onClick: () -> Unit, before: Dp, after: Dp) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pulled by animateDpAsState(if (pressed) PULLED else 0.dp, tween(PULL_MILLIS), label = "pulled")
    val spine = ImageBitmap.imageResource(spineArt(diary.year))
    val description = stringResource(R.string.archive_diary_year, diary.year) + ", " +
        pluralStringResource(R.plurals.archive_diary_entries, diary.entries, diary.entries)
    Spacer(
        modifier = Modifier
            .fillMaxHeight()
            .width(before + BookWidth + after)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClickLabel = stringResource(R.string.archive_diary_open),
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = description }
            .litBy(light, near = true)
            .drawBehind {
                val foot = size.height - (BookLift + SpineFoot * SPINE_SCALE + pulled).toPx()
                val left = (before - SpineLeft * SPINE_SCALE).toPx()
                drawArt(spine, Offset(left, foot), (SpineWidth * SPINE_SCALE).toPx())
            },
    )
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

/** 다이어리와 구슬의 벽감이 나란히 설 때 함께 쓰는 높이. */
internal val GroupHeight = 132.dp

/** 첫 책 앞과 마지막 책 뒤의 빈 자리. */
private val BooksStart = 28.dp
private val BooksEnd = 28.dp

/** 책은 돌의 앞 모서리보다 이만큼 안쪽에 선다. */
private val BookLift = 3.dp

// 다이어리 책등 그림 (78×188dp): 책등은 왼쪽에서 14dp, 바닥은 위에서 172dp. 책등 폭 25.4dp
private const val SPINE_SCALE = 0.6f
private val SpineWidth = 78.dp
private val SpineLeft = 14.dp
private val SpineFoot = 172.dp
private val BookWidth = 16.2.dp

// 책 그림자 그림 (200×144dp): 책은 왼쪽 46dp 부터 94dp 까지, 돌 앞 모서리는 아래에서 4dp
private const val SHADOW_HEIGHT = 144f
private const val SHADOW_LEFT = 46f
private const val SHADOW_RIGHT = 106f
private const val SHADOW_BELOW = 4f
private val BookShadow = SlicedArt(200f, part = Rect(0f, 0f, 200f, SHADOW_HEIGHT), keep = Rect(54f, 40f, 112f, 40f))

/** 밤에는 해가 없어 그림자가 이만큼 옅어진다. */
internal const val NIGHT_FADE = 0.55f

private val PULLED = 5.dp
private const val PULL_MILLIS = 140
