package com.habittracker.bitra.feature.habitdetail

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BeadDot
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconImage
import com.habittracker.bitra.core.model.JarMember
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

// 한 해 보기 아래 날짜 카드(월 보기에서는 시트)의 구슬 목록 줄.

/**
 * 고른 날에 담은 구슬을 담은 순서대로 한 줄씩. 함께 채우는 병이면 누가 담았는지 붙이고, 상대 구슬의 메모는 볼 수만 있다.
 * 줄이 많아도 이어서 그리므로 스크롤은 부르는 쪽이 맡는다.
 */
@Composable
internal fun DayBeadList(
    state: HabitDetailState,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
    showNotePlaceholder: Boolean = true,
) {
    val timeFormat = remember(state.zone) {
        DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withZone(state.zone)
    }
    Column(modifier = modifier) {
        state.selectedDayBeads.forEachIndexed { index, bead ->
            if (index > 0) RowDivider()
            val editable = state.shared?.isMine(bead) ?: true
            BeadRow(
                number = index + 1,
                time = timeFormat.format(bead.droppedAt),
                note = bead.note,
                owner = state.shared?.owner(bead),
                showPlaceholder = showNotePlaceholder,
                onClick = if (editable) {
                    { onIntent(HabitDetailNoteIntent.EditBeadNote(bead.id)) }
                } else {
                    null
                },
            )
        }
    }
}

@Composable
internal fun RowDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .padding(start = BADGE_SIZE + ROW_GAP)
            .fillMaxWidth()
            .height(1.dp)
            .background(RowLine),
    )
}

/**
 * 구슬 한 알 (목록 줄): 왼쪽 동그라미에 몇 번째 구슬인지, 가운데 굵은 시각과 그 아래 메모(없으면 흐린 "메모 남기기"),
 * 고칠 수 있으면 끝에 꺾쇠. 함께 채우는 병이면 시각 앞에 담은 사람의 색 점과 이름을 붙인다.
 * [onClick] 이 없으면 누를 수 없다(상대 구슬). [showPlaceholder] 가 꺼져 있으면 메모 없는 줄은 시각만 두고 세로 가운데에 놓인다.
 */
@Composable
internal fun BeadRow(
    number: Int,
    time: String,
    note: String?,
    owner: JarMember?,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    showPlaceholder: Boolean = true,
) {
    val clickLabel = stringResource(
        if (note == null) R.string.habit_detail_note_title else R.string.habit_detail_note_edit_title,
    )
    val numberLabel = stringResource(R.string.habit_detail_day_bead_number, number)
    val placeholder = stringResource(R.string.habit_detail_note_title)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .then(
                if (onClick == null) {
                    Modifier
                } else {
                    Modifier.clickable(onClickLabel = clickLabel, role = Role.Button, onClick = onClick)
                },
            )
            .padding(vertical = 10.dp)
            .semantics(mergeDescendants = true) {},
    ) {
        NumberBadge(number = number, label = numberLabel)
        Column(modifier = Modifier.weight(1f).padding(start = ROW_GAP)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                owner?.let {
                    BeadDot(it.color)
                    Text(
                        text = it.displayLabel(),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(start = 6.dp, end = 8.dp),
                    )
                }
                Text(text = time, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            }
            (note ?: placeholder.takeIf { onClick != null && showPlaceholder })?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (note != null) {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = NOTE_ALPHA)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = PLACEHOLDER_ALPHA)
                    },
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        if (onClick != null) {
            BitraIconImage(
                icon = BitraIcon.Chevron,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
    }
}

/** 목록 줄 왼쪽의 몇 번째 구슬인지 보여주는 동그라미. 읽어 줄 때는 "1번째 구슬"처럼 읽는다. */
@Composable
private fun NumberBadge(number: Int, label: String, modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(BADGE_SIZE)
            .background(CountFill, CircleShape)
            .clearAndSetSemantics { contentDescription = label },
    ) {
        Text(
            text = number.toString(),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = CountInk,
        )
    }
}

private const val NOTE_ALPHA = 0.8f
private const val PLACEHOLDER_ALPHA = 0.9f
private val BADGE_SIZE = 32.dp
private val ROW_GAP = 14.dp
private val RowLine = Color(0xFFEBE4DA)
internal val CountFill = Color(0xFFEEE1CE)
internal val CountInk = Color(0xFF5B4330)
