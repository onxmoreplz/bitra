package com.habittracker.bitra.feature.habitdetail

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BeadDot
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconImage
import com.habittracker.bitra.core.model.BeadColor
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

// 월 보기 시트의 구슬 목록 (2026-12-14 시안): 한 줄에 "구슬 색 동그라미 · 시각 · 메모 · 꺾쇠".
// 한 해 보기의 날짜 카드(`DayBeadList`)는 시각 아래에 메모를 두는 다른 모양이라 따로 둔다.

/**
 * 고른 날에 담은 구슬을 담은 순서대로 한 줄씩. 왼쪽의 작은 구슬들은 가는 끈에 꿴 듯 이어진다 (2026-12-22).
 * 구슬은 그 구슬의 색이다: 함께 채우는 병이면 담은 사람의 색,
 * 개인 병이면 습관의 구슬 색 구성에서 그 구슬 차례의 색. 상대 구슬은 볼 수만 있다.
 * 줄이 많아도 이어서 그리므로 스크롤은 부르는 쪽이 맡는다.
 */
@Composable
internal fun MonthBeadList(
    state: HabitDetailState,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val timeFormat = remember(state.zone) {
        DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withZone(state.zone)
    }
    Column(modifier = modifier) {
        state.selectedDayBeads.forEachIndexed { index, bead ->
            if (index > 0) RowDivider(modifier = Modifier.padding(start = BEAD_SIZE + BEAD_GAP))
            val owner = state.shared?.owner(bead)
            val order = state.drops.indexOfFirst { it.id == bead.id }.coerceAtLeast(0)
            val color = owner?.color ?: state.beadStyle.colorAt(order)
            val editable = state.shared?.isMine(bead) ?: true
            MonthBeadRow(
                time = timeFormat.format(bead.droppedAt),
                note = bead.note,
                color = color,
                strungAbove = index > 0,
                strungBelow = index < state.selectedDayBeads.lastIndex,
                ownerLabel = owner?.displayLabel(),
                onClick = if (editable) {
                    { onIntent(HabitDetailNoteIntent.EditBeadNote(bead.id)) }
                } else {
                    null
                },
            )
        }
    }
}

/**
 * 구슬 한 알 (월 보기 시트 줄): 색 동그라미, "시각 · 메모"(메모가 없으면 시각만), 고칠 수 있으면 끝에 꺾쇠.
 * 앞뒤 구슬이 있으면([strungAbove]·[strungBelow]) 그쪽으로 끈이 이어진다.
 * 함께 채우는 병이면 시각 앞에 담은 사람 이름을 붙인다. [onClick] 이 없으면 누를 수 없다(상대 구슬).
 */
@Composable
private fun MonthBeadRow(
    time: String,
    note: String?,
    color: BeadColor,
    strungAbove: Boolean,
    strungBelow: Boolean,
    ownerLabel: String?,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val clickLabel = stringResource(
        if (note == null) R.string.habit_detail_note_title else R.string.habit_detail_note_edit_title,
    )
    val separator = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = SEPARATOR_ALPHA)
    val line = remember(time, note, ownerLabel, separator) {
        buildAnnotatedString {
            ownerLabel?.let {
                withStyle(SpanStyle(fontWeight = FontWeight.Medium)) { append(it) }
                append("  ")
            }
            withStyle(SpanStyle(fontWeight = FontWeight.Medium)) { append(time) }
            note?.let {
                withStyle(SpanStyle(color = separator)) { append("  ·  ") }
                append(it)
            }
        }
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = ROW_HEIGHT)
            .then(
                if (onClick == null) {
                    Modifier
                } else {
                    Modifier.clickable(onClickLabel = clickLabel, role = Role.Button, onClick = onClick)
                },
            )
            .drawBehind { drawString(strungAbove, strungBelow) }
            .padding(vertical = ROW_VERTICAL)
            .semantics(mergeDescendants = true) {},
    ) {
        BeadDot(color = color, size = BEAD_SIZE)
        Text(
            text = line,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f).padding(start = BEAD_GAP),
        )
        if (onClick != null) {
            BitraIconImage(
                icon = BitraIcon.Chevron,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = CHEVRON_ALPHA),
                modifier = Modifier.padding(start = BEAD_GAP),
            )
        }
    }
}

/** 구슬을 꿴 끈: 구슬 가운데를 지나 앞뒤 줄로 이어진다. 줄 사이 구분선(1dp) 자리까지 넘겨 끊겨 보이지 않게 한다. */
private fun DrawScope.drawString(above: Boolean, below: Boolean) {
    val x = BEAD_SIZE.toPx() / 2f
    val top = if (above) -DIVIDER.toPx() else center.y
    val bottom = if (below) size.height else center.y
    if (above || below) drawLine(StringColor, Offset(x, top), Offset(x, bottom), strokeWidth = STRING_WIDTH.toPx())
}

private const val SEPARATOR_ALPHA = 0.5f
private const val CHEVRON_ALPHA = 0.6f
private val ROW_HEIGHT = 52.dp
private val ROW_VERTICAL = 10.dp
private val BEAD_SIZE = 12.dp
private val BEAD_GAP = 14.dp
private val DIVIDER = 1.dp
private val STRING_WIDTH = 1.dp
private val StringColor = Color(0xFFC3A78D)
