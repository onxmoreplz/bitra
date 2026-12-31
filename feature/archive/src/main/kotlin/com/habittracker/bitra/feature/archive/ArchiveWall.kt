package com.habittracker.bitra.feature.archive

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.jarscene.beadName
import java.time.temporal.ChronoUnit

/**
 * 보관함의 위쪽 벽 (2026-12-30): 왼쪽에 다이어리를 꽂은 책 선반, 오른쪽에 구슬 장식장이 걸려 있다.
 * 두 이름이 한 줄에, 선반의 밑과 장식장의 밑이 한 줄에 온다. 장식장에는 한 해에 받을 수 있는 구슬이 모두 보인다.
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
    val diaries = remember(state.diaries) { DiaryRow(state.diaries.sortedBy { it.half }) }
    val opensCabinet = Modifier.clickable(
        interactionSource = null,
        indication = null,
        onClickLabel = stringResource(R.string.archive_beads_open),
        role = Role.Button,
        onClick = { onIntent(ArchiveIntent.OpenBeadCabinet) },
    )
    Column(modifier = modifier.fillMaxWidth().padding(top = HeadingTop)) {
        Row {
            GroupHeading(
                title = stringResource(R.string.archive_books),
                detail = diaryDetail(diaries),
                start = VitrineSide,
                modifier = Modifier.width(plan.cabinetLeft - HeadingApart),
            )
            state.cabinet?.let { cabinet ->
                GroupHeading(
                    title = stringResource(R.string.archive_beads),
                    detail = cabinetDetail(cabinet),
                    start = HeadingApart,
                    modifier = Modifier.weight(1f).padding(end = VitrineSide).then(opensCabinet),
                )
            }
        }
        Box(modifier = Modifier.padding(top = HeadingGap).fillMaxWidth().height(plan.cabinetHeight + WallBelow)) {
            BookShelf(
                row = diaries,
                light = light,
                plan = plan,
                onOpen = { onIntent(ArchiveIntent.OpenDiary(it)) },
                modifier = Modifier.offset(y = plan.bookFoot - BookRoom * plan.unit),
            )
            state.cabinet?.let { cabinet ->
                val name = stringResource(R.string.archive_beads)
                BeadCabinetView(
                    cabinet = cabinet,
                    light = light,
                    width = plan.pictureWidth,
                    modifier = Modifier
                        .offset(x = plan.pictureLeft, y = plan.pictureTop)
                        .then(opensCabinet)
                        .semantics { contentDescription = name },
                )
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

/** "17 / 30 · 고양이 · D-3". 오늘의 구슬이거나 한 해가 끝났으면 "17 / 30 · 오늘의 구슬 · 고양이". */
@Composable
private fun cabinetDetail(cabinet: BeadCabinet): String {
    val shown = cabinet.shown
    val progress = stringResource(R.string.archive_beads_progress, cabinet.earnedCount, cabinet.slots.size)
    val name = stringResource(shown.day.bead.beadName)
    val left = ChronoUnit.DAYS.between(cabinet.today, shown.day.date).toInt()
    val next = if (left > 0) {
        listOf(name, pluralStringResource(R.plurals.archive_beads_countdown, left, left))
    } else {
        listOf(slotStatus(shown, cabinet.today), name)
    }
    return (listOf(progress) + next).joinToString(" · ")
}

private val HeadingTop = 26.dp
private val HeadingGap = 14.dp

/** 두 제목 사이의 틈. */
private val HeadingApart = 10.dp

/** 장식장 아래로 그림자가 지는 벽. */
private val WallBelow = 26.dp
