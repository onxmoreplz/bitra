package com.habittracker.bitra.feature.archive

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.DiaryCover
import com.habittracker.bitra.core.designsystem.component.WallShelfInset
import com.habittracker.bitra.core.designsystem.component.drawPlankImage
import com.habittracker.bitra.core.model.DiaryVolume

/**
 * 지난해 다이어리를 세워 꽂는 책꽂이 (2026-12-26 사용자 요청, 선반에 눕혀 두던 것을 바꿈). 병 선반과 따로 맨 위 벽에 걸린다.
 * 왼쪽부터 오래된 해 순으로 꽂고, 마지막 권은 큰 나무 구슬이 받친다. 아직 한 권도 없으면 구슬과 안내 글만 있다.
 * 그림은 `scripts/main/render_props.py` 의 `rack`·`spine`·`bookend` 이고, 치수도 그 스크립트와 같다.
 */
@Composable
internal fun BookRack(row: DiaryRow, onOpen: (year: Int) -> Unit, modifier: Modifier = Modifier) {
    val rack = ImageBitmap.imageResource(R.drawable.book_rack)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = WallShelfInset)
            .height(RackTop + RackImageHeight - RackShade),
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().padding(top = RackTop).height(RackImageHeight)) {
            drawPlankImage(rack, RackWidth, RackMargin, size.width)
        }
        if (row.diaries.isEmpty()) {
            Text(
                text = stringResource(R.string.archive_diaries_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = HintTop, start = RackSide, end = RackSide),
            )
        }
        Row(
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier.padding(start = RackSide).height(RackTop + RackPlankTop - BookLift),
        ) {
            row.diaries.forEach { diary -> StandingBook(diary = diary, onClick = { onOpen(diary.year) }) }
            Bookend()
        }
    }
}

/** 책꽂이 한 줄에 꽂히는 권수. 나머지 자리에는 받침 구슬이 선다. */
internal fun booksPerRack(screenWidth: Dp): Int =
    ((screenWidth - WallShelfInset * 2 - RackSide * 2 - BookendWidth) / BookPitch).toInt().coerceAtLeast(1)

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

// 책꽂이 그림 (395×142dp): 책꽂이 폭 363dp, 밑판 앞 윗모서리가 그림 위에서 104dp. 가운데는 결을 따라 늘인다
private val RackWidth = 363.dp
private val RackMargin = 16.dp
private val RackImageHeight = 142.dp
private val RackPlankTop = 104.dp

/** 책이 옆판보다 높이 올라오는 만큼 그림 위에 두는 자리. */
private val RackTop = 62.dp

/** 그림 아래쪽의 벽 그림자. 다음 줄과의 간격은 부르는 쪽이 정한다. */
private val RackShade = 22.dp

/** 옆판 안쪽에서 첫 권까지. */
private val RackSide = 11.dp

/** 안내 글은 뒤쪽 막대보다 위, 책이 설 빈 벽에 적는다. */
private val HintTop = 48.dp

/** 책 바닥은 밑판 앞 모서리보다 이만큼 안쪽(위)에 있다. */
private val BookLift = 3.dp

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
