package com.habittracker.bitra.feature.archive

import androidx.annotation.DrawableRes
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
import com.habittracker.bitra.core.designsystem.component.DiaryCover
import com.habittracker.bitra.core.designsystem.component.Lamp
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.component.diaryHalfName
import com.habittracker.bitra.core.designsystem.component.drawNightHalo
import com.habittracker.bitra.core.designsystem.component.lampLit
import com.habittracker.bitra.core.designsystem.component.litBy
import com.habittracker.bitra.core.designsystem.theme.textDp
import com.habittracker.bitra.core.model.DiaryHalf
import com.habittracker.bitra.core.model.DiaryVolume

/**
 * 왼쪽 벽 끝에서 나온 책 선반 (2026-12-30 사용자 시안). 지난 다이어리를 세워 꽂고, 책 앞을 황동 난간이 지난다.
 * 다이어리가 선반보다 많으면 난간 뒤에서 옆으로 민다. 책의 바닥이 이 상자의 아래 끝이고 판자와 그림자는 그 아래로 넘친다.
 * 그림은 `scripts/main/render_archive_room.py` 의 `shelf`·`blanks` 와 `render_props.py` 의 `spine` 이다.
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
    val plank = ImageBitmap.imageResource(if (isEmpty) R.drawable.archive_shelf_empty else R.drawable.archive_shelf)
    val rail = ImageBitmap.imageResource(R.drawable.archive_shelf_rail)
    val unit = plan.unit
    val length = plan.shelfLength
    val room = (length / unit).value - FIRST_BOOK - LAST_BOOK
    val entries = remember(row) { row.diaries.associateBy { it.half } }
    val books = remember(row, room) {
        if (isEmpty) emptyList() else shelfBooks(row.diaries.map { it.half }, room)
    }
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
            books.forEach { book ->
                val diary = book.book?.let { entries[it] }
                if (diary != null) DiaryBook(diary, unit, onClick = { onOpen(diary.half) }, companion = book.blank)
                if (diary == null && book.blank != null) BlankBook(book.blank, unit)
            }
        }
        Spacer(modifier = Modifier.matchParentSize().then(lamp).shelfArt(rail, unit))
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

/** 지난 다이어리 한 권과 그 옆의 빈 책. 책등이 얇아 옆의 빈 책을 눌러도 이 다이어리가 열린다. 누르는 동안 살짝 뽑혀 올라온다. */
@Composable
private fun DiaryBook(diary: DiaryVolume, unit: Float, onClick: () -> Unit, companion: Int?) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pulled by animateDpAsState(if (pressed) PULLED else 0.dp, tween(PULL_MILLIS), label = "pulled")
    val spine = ImageBitmap.imageResource(spineArt(diary.half))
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
        if (companion != null) BlankBook(companion, unit)
    }
}

/** 아직 해가 없는 책. 마지막 한 권은 옆 책에 기대어 있다. */
@Composable
private fun BlankBook(number: Int, unit: Float) {
    val image = ImageBitmap.imageResource(BlankArt[number - 1])
    val leaning = number == BLANK_WIDTHS.size
    val width = if (leaning) LEANING_WIDTH else BLANK_WIDTHS[number - 1]
    Spacer(
        modifier = Modifier.fillMaxHeight().width(width.dp * unit).drawBehind {
            val stand = if (leaning) LeanGap else 0.dp
            drawArt(
                image = image,
                topLeft = Offset(((stand - BlankLeft) * unit).toPx(), size.height - (BlankFoot * unit).toPx()),
                width = (BlankWidth * unit).toPx(),
            )
        },
    )
}

/** 권마다의 책등 그림. 표지([DiaryCover])와 같은 책을 세워 찍은 것이다. */
@DrawableRes
private fun spineArt(half: DiaryHalf): Int {
    val (first, second) = when (DiaryCover.of(half.year)) {
        DiaryCover.Walnut -> R.drawable.diary_spine_2026_1 to R.drawable.diary_spine_2026_2
        DiaryCover.Terracotta -> R.drawable.diary_spine_2027_1 to R.drawable.diary_spine_2027_2
        DiaryCover.Olive -> R.drawable.diary_spine_2028_1 to R.drawable.diary_spine_2028_2
        DiaryCover.Ink -> R.drawable.diary_spine_2029_1 to R.drawable.diary_spine_2029_2
        DiaryCover.Flax -> R.drawable.diary_spine_2030_1 to R.drawable.diary_spine_2030_2
        DiaryCover.Burgundy -> R.drawable.diary_spine_2031_1 to R.drawable.diary_spine_2031_2
        DiaryCover.Teal -> R.drawable.diary_spine_2032_1 to R.drawable.diary_spine_2032_2
        DiaryCover.Mustard -> R.drawable.diary_spine_2033_1 to R.drawable.diary_spine_2033_2
        DiaryCover.Charcoal -> R.drawable.diary_spine_2034_1 to R.drawable.diary_spine_2034_2
        DiaryCover.Rose -> R.drawable.diary_spine_2035_1 to R.drawable.diary_spine_2035_2
        DiaryCover.Sage -> R.drawable.diary_spine_2036_1 to R.drawable.diary_spine_2036_2
        DiaryCover.Plain -> R.drawable.diary_spine_plain to R.drawable.diary_spine_plain
    }
    return if (half.isFirst) first else second
}

private val BlankArt = listOf(
    R.drawable.archive_blank_1,
    R.drawable.archive_blank_2,
    R.drawable.archive_blank_3,
    R.drawable.archive_blank_4,
    R.drawable.archive_blank_5,
    R.drawable.archive_blank_6,
    R.drawable.archive_blank_7,
)

private val EmptyText = 12.textDp
private val EmptyLine = 18.textDp

/** 난간 위로 글을 띄우는 높이. */
private val EmptyAbove = 30.dp

/** 책이 서는 자리의 높이와, 선반 양 끝에서 책까지의 거리 (그림 dp). */
internal val BookRoom = 76.dp
private const val FIRST_BOOK = 20f
private const val LAST_BOOK = 24f

/** 기댄 책의 밑이 옆 책에서 떨어진 거리. */
private val LeanGap = 8.6.dp

/** 책은 돌아 나온 판자의 앞 모서리보다 이만큼 안쪽에 선다. */
private val BookLift = 1.5.dp

// 선반 그림 (415×200dp): 판자의 오른쪽 끝은 왼쪽에서 345dp, 앞 윗모서리는 위에서 100dp
private val ShelfWidth = 415.dp
private val ShelfOrigin = 345.dp
private val ShelfAbove = 100.dp
private val ShelfShadow = 110.dp

// 빈 책 그림 (40×96dp): 책등 왼쪽 아래는 왼쪽에서 14dp, 위에서 86dp
private val BlankWidth = 40.dp
private val BlankLeft = 14.dp
private val BlankFoot = 86.dp

// 다이어리 책등 그림 (78×188dp): 책등은 왼쪽에서 14dp, 바닥은 위에서 172dp. 책등 폭 25.4dp
private const val SPINE_SCALE = 0.5f
private val SpineWidth = 78.dp
private val SpineLeft = 14.dp
private val SpineFoot = 172.dp

private val PULLED = 5.dp
private const val PULL_MILLIS = 140

/** 책 가운데의 등이 선 자리(선반 길이의 비율), 닿는 거리, 뒤의 벽에 번지는 크기. */
private const val LAMP_AT = 0.5f
private val ShelfLamp = 170.dp
private const val BOOK_GLOW = 1.4f
