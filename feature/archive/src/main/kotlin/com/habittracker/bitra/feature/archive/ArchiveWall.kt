package com.habittracker.bitra.feature.archive

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.Lamp
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.component.paperLit
import com.habittracker.bitra.core.designsystem.theme.DaylightTheme
import com.habittracker.bitra.core.designsystem.theme.textDp
import com.habittracker.bitra.core.jarscene.beadName
import java.time.temporal.ChronoUnit

/**
 * 보관함의 위쪽 벽 (2026-12-30 사용자 시안): 왼쪽에 다이어리를 꽂은 책 선반과 장식장의 종이 카드, 오른쪽에 구슬 장식장이 걸려 있다.
 * 글이 길어지면 선반과 카드가 함께 내려간다.
 */
@Composable
internal fun ArchiveWall(
    state: ArchiveState,
    light: RoomLight,
    screenWidth: Dp,
    onIntent: (ArchiveIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val plan = WallPlan(screenWidth)
    val diaries = remember(state.diaries) { DiaryRow(state.diaries.sortedBy { it.year }) }
    val open = { onIntent(ArchiveIntent.OpenBeadCabinet) }
    val openLabel = stringResource(R.string.archive_beads_open)
    Box(modifier = modifier.fillMaxWidth()) {
        state.cabinet?.let { cabinet ->
            val name = stringResource(R.string.archive_beads)
            BeadCabinetView(
                cabinet = cabinet,
                light = light,
                width = plan.cabinetWidth,
                modifier = Modifier
                    .offset(x = plan.cabinetLeft, y = CabinetTop * plan.unit)
                    .opensCabinet(openLabel, open)
                    .semantics { contentDescription = name },
            )
        }
        Column {
            GroupHeading(
                title = stringResource(R.string.archive_books),
                detail = diaryDetail(diaries),
                start = plan.start,
                modifier = Modifier
                    .width(plan.leftWall)
                    .heightIn(min = HeadingRoom * plan.unit)
                    .padding(top = HeadingTop * plan.unit, bottom = HeadingGap),
            )
            BookShelf(
                row = diaries,
                light = light,
                plan = plan,
                onOpen = { onIntent(ArchiveIntent.OpenDiary(it)) },
            )
            state.cabinet?.let { cabinet ->
                Box(
                    contentAlignment = Alignment.TopEnd,
                    modifier = Modifier
                        .width(plan.leftWall)
                        .padding(top = CardTop * plan.unit, end = CardEnd * plan.unit),
                ) {
                    BeadCard(cabinet = cabinet, light = light, onOpen = open)
                }
            }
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

/** 장식장 옆 벽에 붙인 면 종이: 이름과 받은 수, 다음에 올 구슬. 종이는 글 길이에 맞춰 커진다. */
@Composable
private fun BeadCard(cabinet: BeadCabinet, light: RoomLight, onOpen: () -> Unit) {
    val paper = ImageBitmap.imageResource(R.drawable.archive_card)
    val openLabel = stringResource(R.string.archive_beads_open)
    // 종이는 밤에도 등 아래의 밝은 종이라 글자색은 낮 그대로다
    DaylightTheme {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .widthIn(min = CardNarrowest)
                .opensCabinet(openLabel, onOpen)
                .semantics(mergeDescendants = true) { heading() }
                .paperLit(light) { Lamp(center, size.width) }
                .drawBehind {
                    val unit = 1.dp.toPx()
                    val place = Rect(0f, 0f, size.width, size.height).inflate(CARD_SIDE * unit)
                    drawSliced(paper, CardArt, place, unit)
                }
                .padding(start = 12.dp, top = 11.dp, end = 13.dp, bottom = 12.dp),
        ) {
            Text(
                text = stringResource(R.string.archive_beads),
                style = MaterialTheme.typography.titleMedium.copy(fontSize = CardTitle, lineHeight = CardTitleLine),
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(
                    R.string.archive_beads_count, cabinet.year, cabinet.earnedCount, cabinet.slots.size,
                ),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = CardText, lineHeight = CardLine),
                color = CardSoft,
                modifier = Modifier.padding(top = 2.dp),
            )
            Text(
                text = nextBead(cabinet),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = CardNote, lineHeight = CardLine),
                color = CardAccent,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

/** "다음 구슬 · 고양이 · D-3". 오늘의 구슬이거나 한 해가 끝났으면 "오늘의 구슬 · 고양이". */
@Composable
private fun nextBead(cabinet: BeadCabinet): String {
    val shown = cabinet.shown
    val name = stringResource(shown.day.bead.beadName)
    val left = ChronoUnit.DAYS.between(cabinet.today, shown.day.date).toInt()
    if (left <= 0) return slotStatus(shown, cabinet.today) + " · " + name
    return listOf(
        stringResource(R.string.archive_beads_next),
        name,
        pluralStringResource(R.plurals.archive_beads_countdown, left, left),
    ).joinToString(" · ")
}

private fun Modifier.opensCabinet(label: String, onOpen: () -> Unit): Modifier = clickable(
    interactionSource = null,
    indication = null,
    onClickLabel = label,
    role = Role.Button,
    onClick = onOpen,
)

private val CabinetTop = 50.dp
private val HeadingTop = 44.dp
private val HeadingRoom = 108.dp
private val HeadingGap = 10.dp

/** 책 바닥에서 종이까지, 종이에서 왼쪽 벽 끝까지. */
private val CardTop = 58.dp
private val CardEnd = 8.dp
private val CardNarrowest = 106.dp

// 종이 그림 (164×106dp): 종이 136×78dp 와 둘레 14dp
private const val CARD_SIDE = 14f
private val CardArt = SlicedArt(width = 164f, part = Rect(0f, 0f, 164f, 106f), keep = Rect(26f, 26f, 30f, 30f))

private val CardTitle = 16.textDp
private val CardTitleLine = 21.textDp
private val CardText = 12.textDp
private val CardNote = 11.5.textDp
private val CardLine = 16.textDp
private val CardSoft = Color(0xFF6A6058)
private val CardAccent = Color(0xFF8E4A31)
