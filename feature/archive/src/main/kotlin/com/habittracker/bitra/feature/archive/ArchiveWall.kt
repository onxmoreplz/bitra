package com.habittracker.bitra.feature.archive

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.RoomLight

/**
 * 보관함 맨 위의 구슬 장식장 (2027-01-02 사용자 시안: 벽에 매립). 한 해에 받을 수 있는 구슬이 모두 보이고,
 * 누르면 가까이서 본다.
 */
@Composable
internal fun BeadsWall(
    state: ArchiveState,
    light: RoomLight,
    plan: CasePlan,
    onIntent: (ArchiveIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cabinet = state.cabinet ?: return
    val name = stringResource(R.string.archive_beads)
    val open = Modifier.clickable(
        interactionSource = null,
        indication = null,
        onClickLabel = stringResource(R.string.archive_beads_open),
        role = Role.Button,
        onClick = { onIntent(ArchiveIntent.OpenBeadCabinet) },
    )
    // 장의 안쪽 몸통이 선반·병 장과 같은 폭이 되게 그림을 맞춘다
    val art = BeadCabinetArt.Shelf
    val scale = plan.width / art.body.width.dp
    Column(modifier = modifier.fillMaxWidth().padding(top = HeadingTop)) {
        GroupHeading(
            title = name,
            detail = stringResource(R.string.archive_beads_progress, cabinet.earnedCount, cabinet.slots.size),
            start = plan.side,
            modifier = open,
        )
        Box(modifier = Modifier.padding(top = HeadingGap).fillMaxWidth().height(art.body.height.dp * scale)) {
            BeadCabinetView(
                cabinet = cabinet,
                light = light,
                width = art.picture.width.dp * scale,
                modifier = Modifier
                    .offset(x = plan.side - art.body.left.dp * scale, y = -art.body.top.dp * scale)
                    .then(open)
                    .semantics { contentDescription = name },
            )
        }
    }
}

/** 지난 다이어리를 꽂은 선반. */
@Composable
internal fun DiaryWallSection(
    state: ArchiveState,
    light: RoomLight,
    plan: CasePlan,
    onIntent: (ArchiveIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val diaries = remember(state.diaries) { DiaryRow(state.diaries.sortedBy { it.half }) }
    Column(modifier = modifier.fillMaxWidth().padding(top = SectionTop)) {
        GroupHeading(
            title = stringResource(R.string.archive_books),
            detail = pluralStringResource(R.plurals.archive_diaries, diaries.diaries.size, diaries.diaries.size),
            start = plan.side,
        )
        BookShelf(
            row = diaries,
            light = light,
            plan = plan,
            onOpen = { onIntent(ArchiveIntent.OpenDiary(it)) },
            modifier = Modifier.padding(start = plan.side, top = HeadingGap, bottom = ShelfBelow),
        )
    }
}

private val HeadingTop = 18.dp
private val HeadingGap = 12.dp
private val SectionTop = 22.dp

/** 선반 판자와 그 그림자가 지는 벽. */
private val ShelfBelow = 30.dp
