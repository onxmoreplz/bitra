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

/**
 * 보관함의 위쪽 벽 (2026-12-30): 왼쪽에 다이어리를 꽂은 책 선반, 오른쪽에 구슬 장식장이 걸려 있다.
 * 이름 아래에는 수만 짧게 적는다 (2026-12-31 사용자 요청). 두 이름이 한 줄에, 선반의 밑과 장식장의 밑이 한 줄에 온다. 장식장에는 한 해에 받을 수 있는 구슬이 모두 보인다.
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
                detail = diaries.diaries.size.takeIf { it > 0 }
                    ?.let { pluralStringResource(R.plurals.archive_diaries, it, it) },
                start = RoomSide,
                modifier = Modifier.width(plan.cabinetLeft - HeadingApart),
            )
            state.cabinet?.let { cabinet ->
                GroupHeading(
                    title = stringResource(R.string.archive_beads),
                    detail = stringResource(
                        R.string.archive_beads_progress, cabinet.earnedCount, cabinet.slots.size,
                    ),
                    start = HeadingApart,
                    modifier = Modifier.weight(1f).padding(end = RoomSide).then(opensCabinet),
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

private val HeadingTop = 26.dp
private val HeadingGap = 14.dp

/** 두 제목 사이의 틈. */
private val HeadingApart = 10.dp

/** 장식장 아래로 그림자가 지는 벽. */
private val WallBelow = 26.dp
