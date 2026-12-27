package com.habittracker.bitra.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.R
import com.habittracker.bitra.core.designsystem.theme.DayNight
import com.habittracker.bitra.core.designsystem.theme.GowunDodum
import com.habittracker.bitra.core.designsystem.theme.textDp
import com.habittracker.bitra.core.model.BeadColor
import com.habittracker.bitra.core.model.BeadDrop
import java.time.ZoneId

/**
 * 실에 꿰인 한 줄: 왼쪽에 구슬([bead], 없으면 실만), 오른쪽에 글. 실은 줄마다 이어 그려 한 가닥으로 보이고,
 * 마지막 줄에서 구슬 아래로 조금 늘어져 매듭으로 끝난다. [column] 은 실이 가운데로 지나는 왼쪽 칸의 폭이다.
 * 상세 화면의 메모 시트·기록 화면과 보관함의 병 화면이 같이 쓴다 (2026-12-27 feature:habit-detail 에서 옮김).
 */
@Composable
fun ThreadRow(
    bead: BeadColor?,
    first: Boolean,
    last: Boolean,
    modifier: Modifier = Modifier,
    column: Dp = THREAD_COLUMN,
    color: Color = ThreadColor.now,
    content: @Composable RowScope.() -> Unit,
) {
    val top = if (first) FIRST_GAP else 0.dp
    Row(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .drawBehind {
                val x = column.toPx() / 2f
                val beadY = (top + NoteLineHeight / 2).toPx()
                val end = if (last) beadY + (if (bead == null) 0.dp else TAIL).toPx() else size.height
                // 첫 줄은 병이 선 선에서부터 내려온다
                val start = if (first) -LineRise.toPx() else 0f
                drawLine(color, Offset(x, start), Offset(x, end), strokeWidth = THREAD_WIDTH.toPx())
                if (last) drawCircle(color, radius = KNOT.toPx(), center = Offset(x, end))
            }
            .padding(top = top, bottom = if (last) 0.dp else ROW_GAP),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(column, NoteLineHeight)) {
            bead?.let { BeadDot(color = it, size = BEAD) }
        }
        content()
    }
}

/** 메모 한 줄과 그 아래 담은 날·몇 번째 구슬. */
@Composable
fun ThreadNote(drop: BeadDrop, ordinal: Int, zone: ZoneId, modifier: Modifier = Modifier) {
    val date = rememberDateFormat(NOTE_DATE_SKELETON).format(drop.droppedAt.atZone(zone))
    Column(modifier = modifier) {
        Text(text = drop.note.orEmpty(), style = NoteStyle, color = MaterialTheme.colorScheme.onBackground)
        Text(
            text = date + SEPARATOR + beadOrdinalText(ordinal),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@Composable
fun NoThreadNotes(
    modifier: Modifier = Modifier,
    title: String = stringResource(R.string.jar_notes_empty),
) {
    Column(modifier = modifier) {
        Text(text = title, style = NoteStyle, color = MaterialTheme.colorScheme.onBackground)
        Text(
            text = stringResource(R.string.jar_notes_empty_hint),
            style = MaterialTheme.typography.bodySmall.copy(lineHeight = HintLine),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

private const val NOTE_DATE_SKELETON = "yMMMd"
private const val SEPARATOR = " · "

/** 병과 실, 구슬이 가운데를 맞추는 왼쪽 칸. 글은 모두 이 칸 오른쪽에서 시작한다. */
val THREAD_COLUMN = 76.dp
private val BEAD = 22.dp

/** 병이 선 선에서 첫 메모까지, 메모와 메모 사이. */
private val FIRST_GAP = 36.dp
private val ROW_GAP = 32.dp

/** 마지막 구슬 아래로 늘어진 실의 길이와 매듭. */
private val TAIL = 34.dp
private val KNOT = 2.dp

/** 첫 줄의 실은 병이 선 선에서 시작한다: 이 줄 위 끝에서 그만큼 위. */
private val LineRise = 4.dp
private val THREAD_WIDTH = 1.dp
/** 시트 바탕 위의 실. */
private val ThreadColor = DayNight(Color(0xFFD5CBBF), Color(0xFFA79C8E))
private val HintLine = 19.textDp

/** 메모 첫 줄의 높이. 구슬이 이 줄의 한가운데에 온다. */
private val NoteLineHeight = 26.dp

/** 사용자가 적은 글은 다이어리와 같은 글꼴로 보인다. */
val NoteStyle = TextStyle(
    fontFamily = GowunDodum,
    fontSize = 17.textDp,
    lineHeight = 26.textDp,
    color = Color(0xFF2D2926),
    lineBreak = LineBreak.Paragraph,
)
