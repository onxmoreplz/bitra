package com.habittracker.bitra.feature.habitdetail
import java.util.Locale

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconButton
import com.habittracker.bitra.core.designsystem.component.BitraSheet
import com.habittracker.bitra.core.designsystem.component.BitraTextButton
import com.habittracker.bitra.core.designsystem.component.NoThreadNotes
import com.habittracker.bitra.core.designsystem.component.NoteStyle
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.component.ThreadRow
import com.habittracker.bitra.core.designsystem.component.alignTextButtonStart
import com.habittracker.bitra.core.designsystem.component.asDateTitle
import com.habittracker.bitra.core.designsystem.component.rememberDateFormat
import com.habittracker.bitra.core.designsystem.component.rememberTimeFormat
import com.habittracker.bitra.core.model.BeadColor
import com.habittracker.bitra.core.model.BeadDrop

/** 이 해에 남긴 메모를 최근 것부터 실에 꿴다. 처음에는 몇 장만 보이고 나머지는 눌러 편다. */
@Composable
internal fun HistoryNotes(
    state: HabitDetailState,
    history: HistoryYear,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showAll by rememberSaveable(history.year) { mutableStateOf(false) }
    val noted = history.noted
    val shown = if (showAll) noted else noted.take(FIRST_NOTES)
    val dayFormat = rememberDateFormat(NOTE_DAY_SKELETON)
    val timeFormat = rememberTimeFormat()
    Column(modifier = modifier.fillMaxWidth()) {
        HistoryHeading(title = stringResource(R.string.habit_detail_history_notes), hint = null)
        // 실이 제목 글자에 닿지 않게 띄운다
        Column(modifier = Modifier.padding(start = HISTORY_SIDE, end = HISTORY_SIDE, top = 14.dp)) {
            if (noted.isEmpty()) {
                ThreadRow(bead = null, first = true, last = true, column = NARROW_THREAD) {
                    NoThreadNotes(
                        title = stringResource(R.string.habit_detail_history_no_notes),
                        modifier = Modifier.padding(start = THREAD_TEXT_GAP),
                    )
                }
            }
            shown.forEachIndexed { row, drop ->
                val at = drop.droppedAt.atZone(state.zone)
                NotedBeadRow(
                    drop = drop,
                    detail = listOf(dayFormat.format(at), timeFormat.format(at)).joinToString(DETAIL_SEPARATOR),
                    state = state,
                    first = row == 0,
                    last = row == shown.lastIndex,
                    onIntent = onIntent,
                )
            }
            if (shown.size < noted.size) {
                BitraTextButton(
                    text = pluralStringResource(R.plurals.habit_detail_history_all_notes, noted.size, noted.size),
                    onClick = { showAll = true },
                    modifier = Modifier.padding(top = 28.dp).alignTextButtonStart(),
                )
            }
        }
    }
}

/** 고른 날에 담은 구슬들. 누르면 메모를 쓰거나 고치고, 화살표로 앞뒤의 담은 날로 넘긴다. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HistoryDaySheet(state: HabitDetailState, onIntent: (HabitDetailIntent) -> Unit) {
    if (state.selectedDayBeads.isEmpty()) return
    BitraSheet(onDismissRequest = { onIntent(HabitDetailIntent.CloseBoardDay) }) {
        HistoryDayContent(state = state, onIntent = onIntent)
    }
}

@Composable
internal fun HistoryDayContent(
    state: HabitDetailState,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val day = state.selectedBoardDay ?: return
    val beads = state.selectedDayBeads
    val timeFormat = rememberTimeFormat()
    Column(modifier = modifier.fillMaxWidth().padding(horizontal = HISTORY_SIDE)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = rememberDateFormat(DAY_SKELETON).format(day).asDateTitle(Locale.getDefault()),
                style = MaterialTheme.typography.titleLarge.copy(fontSize = HeadingSize),
                modifier = Modifier.weight(1f),
            )
            BitraIconButton(
                icon = BitraIcon.Back,
                contentDescription = stringResource(R.string.habit_detail_history_earlier),
                onClick = { onIntent(HabitDetailIntent.ShowEarlierBoardDay) },
                enabled = state.earlierBoardDay != null,
            )
            BitraIconButton(
                icon = BitraIcon.Forward,
                contentDescription = stringResource(R.string.habit_detail_history_later),
                onClick = { onIntent(HabitDetailIntent.ShowLaterBoardDay) },
                enabled = state.laterBoardDay != null,
                // 화살표 끝이 글줄의 오른쪽 끝과 나란하도록
                modifier = Modifier.offset(x = 12.dp),
            )
        }
        Column(
            modifier = Modifier
                .heightIn(max = DAY_LIST_MAX)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 28.dp),
        ) {
            beads.forEachIndexed { index, drop ->
                val owner = state.shared?.owner(drop)?.let { ownerName(state, it.uid) ?: it.displayLabel() }
                NotedBeadRow(
                    drop = drop,
                    detail = listOfNotNull(owner, timeFormat.format(drop.droppedAt.atZone(state.zone)))
                        .joinToString(DETAIL_SEPARATOR),
                    state = state,
                    first = index == 0,
                    last = index == beads.lastIndex,
                    onIntent = onIntent,
                )
            }
        }
    }
}

@Composable
private fun ownerName(state: HabitDetailState, uid: String): String? =
    if (uid == state.shared?.myUid) stringResource(R.string.habit_detail_shared_you) else null

/** 실에 꿴 구슬 한 알과 그 메모. 상대의 구슬은 볼 수만 있고, 메모가 없으면 남겨 보라고 옅게 권한다. */
@Composable
private fun NotedBeadRow(
    drop: BeadDrop,
    detail: String,
    state: HabitDetailState,
    first: Boolean,
    last: Boolean,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val mine = state.shared?.isMine(drop) ?: true
    val label = stringResource(
        if (drop.note == null) R.string.habit_detail_note_title else R.string.habit_detail_note_edit_title,
    )
    val click = if (mine) {
        Modifier.clickable(onClickLabel = label, role = Role.Button) {
            onIntent(HabitDetailNoteIntent.EditBeadNote(drop.id))
        }
    } else {
        Modifier
    }
    ThreadRow(
        bead = rememberColorOf(state, drop),
        first = first,
        last = last,
        column = NARROW_THREAD,
        modifier = modifier.then(click),
    ) {
        Column(modifier = Modifier.weight(1f).padding(start = THREAD_TEXT_GAP)) {
            val note = drop.note
            when {
                note != null -> Text(text = note, style = NoteStyle, color = MaterialTheme.colorScheme.onBackground)
                mine -> Text(
                    text = stringResource(R.string.habit_detail_add_note),
                    style = NoteStyle,
                    color = HistoryInk.faint,
                )
            }
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = HistoryInk.quiet,
                // 메모가 없는 상대 구슬은 시각만 있다. 구슬 가운데 높이에 맞춘다
                modifier = Modifier.padding(top = if (note != null || mine) 3.dp else 5.dp),
            )
        }
    }
}

@Composable
private fun rememberColorOf(state: HabitDetailState, drop: BeadDrop): BeadColor =
    remember(state.drops, state.shared, drop.id) {
        val index = state.drops.indexOfFirst { it.id == drop.id }.coerceAtLeast(0)
        state.colorOf(drop, index % state.jarSize.beads)
    }

private const val FIRST_NOTES = 4
private const val DAY_SKELETON = "EEEEMMMMd"
private const val NOTE_DAY_SKELETON = "MMMd"
private const val DETAIL_SEPARATOR = " · "
private val DAY_LIST_MAX = 440.dp

/** 기록 화면의 실은 글줄의 왼쪽 끝에 걸린다 (완성 병 시트에서는 병 가운데에 걸려 더 넓다). */
private val NARROW_THREAD = 22.dp
private val THREAD_TEXT_GAP = 22.dp
