package com.habittracker.bitra.feature.habitdetail

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraButton
import com.habittracker.bitra.core.designsystem.component.BitraSheet
import com.habittracker.bitra.core.designsystem.component.BitraAccent
import com.habittracker.bitra.core.designsystem.component.NoteStyle
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.component.beadOrdinalText
import com.habittracker.bitra.core.designsystem.component.drawBead
import com.habittracker.bitra.core.designsystem.component.rememberBeadSprites
import com.habittracker.bitra.core.designsystem.component.rememberDateFormat
import com.habittracker.bitra.core.designsystem.component.rememberTimeFormat
import com.habittracker.bitra.core.designsystem.theme.textDp
import com.habittracker.bitra.core.model.BeadColor
import com.habittracker.bitra.core.model.BeadDrop
import kotlinx.coroutines.launch
import java.time.ZonedDateTime

/**
 * 구슬 한 알에 메모를 쓰는 시트 (2026-12-24 개편, 면지 그림을 없앰). 어느 구슬인지 머리에 보이고, 그 아래 흰 바탕에 바로 쓴다.
 * 새 메모면 바로 키보드가 뜬다. 시트는 키보드 위로 올라온다. 바깥을 누르거나 끌어내리면 저장하지 않고 닫는다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BeadNoteSheet(
    form: BeadNoteForm,
    bead: NotedBead,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    BitraSheet(
        onDismissRequest = { onIntent(HabitDetailNoteIntent.CancelBeadNote) },
        sheetState = sheet,
        modifier = modifier,
    ) {
        BeadNoteContent(
            form = form,
            bead = bead,
            onType = { onIntent(HabitDetailNoteIntent.TypeBeadNote(it)) },
            // 키보드와 시트가 내려간 뒤에 저장하고 닫는다 (갑자기 사라지지 않게)
            onSave = {
                keyboard?.hide()
                scope.launch {
                    sheet.hide()
                    onIntent(HabitDetailNoteIntent.SaveBeadNote)
                }
            },
        )
    }
}

/** 메모를 남기는 구슬. [ordinal] 은 병 안에서 몇 번째인지(1부터), [at] 은 담은 시각이다. */
internal data class NotedBead(val ordinal: Int, val color: BeadColor, val at: ZonedDateTime)

/** 구슬 [drop] 의 색: 함께 채우는 병이면 담은 사람의 색, 개인 병이면 병 안의 차례([inJar], 0부터)로 정한다. */
internal fun HabitDetailState.colorOf(drop: BeadDrop, inJar: Int): BeadColor =
    shared?.owner(drop)?.color ?: beadStyle.colorAt(inJar)

/** 지금 메모를 쓰는 구슬. 창이 닫혀 있거나 구슬이 없어졌으면 null. */
internal val HabitDetailState.notedBead: NotedBead?
    get() {
        val index = drops.indexOfFirst { it.id == noteEditor?.beadId }
        if (index < 0) return null
        val inJar = index % jarSize.beads
        val drop = drops[index]
        return NotedBead(
            ordinal = inJar + 1,
            color = colorOf(drop, inJar),
            at = drop.droppedAt.atZone(zone),
        )
    }

@Composable
internal fun BeadNoteContent(
    form: BeadNoteForm,
    bead: NotedBead,
    onType: (String) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    // 이미 남긴 메모를 고칠 때는 키보드를 띄우지 않는다. 새로 쓸 때만 바로 입력할 수 있게 한다 (2026-12-15)
    LaunchedEffect(Unit) { if (!form.isEditing) focusRequester.requestFocus() }
    val removes = form.isEditing && form.text.isBlank()
    val canSave = form.text.isNotBlank() || removes
    Column(
        modifier = modifier
            // 가로 화면처럼 키보드 위가 좁으면 스크롤한다
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, bottom = 16.dp),
    ) {
        BeadHeading(bead = bead)
        NoteField(
            text = form.text,
            onType = onType,
            onDone = { if (canSave) onSave() },
            modifier = Modifier.padding(top = 26.dp).focusRequester(focusRequester),
        )
        NoteThread(length = form.text.length, color = bead.color, modifier = Modifier.padding(top = 14.dp))
        BitraButton(
            // 있던 메모를 비우면 저장이 곧 지우기다. 안내 글 대신 버튼이 그렇게 말한다
            text = stringResource(if (removes) R.string.habit_detail_note_remove else R.string.habit_detail_note_save),
            onClick = onSave,
            enabled = canSave,
            modifier = Modifier.fillMaxWidth().padding(top = 26.dp),
        )
    }
}

/** 어느 구슬인지: "4번째 구슬", 담은 날짜와 시각. 구슬은 아래 실에 꿰여 있다. */
@Composable
private fun BeadHeading(bead: NotedBead, modifier: Modifier = Modifier) {
    val date = rememberDateFormat(DATE_SKELETON).format(bead.at)
    val time = rememberTimeFormat().format(bead.at)
    Column(modifier = modifier) {
        Text(
            text = beadOrdinalText(bead.ordinal),
            style = MaterialTheme.typography.titleLarge.copy(fontSize = HeadingSize),
        )
        Text(
            text = date + DATE_TIME_SEPARATOR + time,
            style = MaterialTheme.typography.bodyMedium,
            color = QuietInk.now,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}

/** 흰 바탕에 바로 쓰는 칸. 길어지면 줄이 바뀌며 아래 실이 함께 내려간다. */
@Composable
private fun NoteField(
    text: String,
    onType: (String) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BasicTextField(
        value = text,
        // 한 줄 메모라 붙여 넣은 줄바꿈은 띄어쓰기로 편다
        onValueChange = { onType(it.replace('\n', ' ')) },
        textStyle = WritingStyle.copy(color = MaterialTheme.colorScheme.onBackground),
        cursorBrush = SolidColor(BitraAccent.now),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        modifier = modifier.fillMaxWidth(),
        decorationBox = { inner ->
            Box(modifier = Modifier.heightIn(min = NOTE_MIN_HEIGHT)) {
                if (text.isEmpty()) {
                    Text(
                        text = stringResource(R.string.habit_detail_note_placeholder),
                        style = WritingStyle,
                        color = FaintInk.now,
                    )
                }
                inner()
            }
        },
    )
}

/**
 * 글 아래의 실 (2026-12-24): 메모를 쓰는 구슬이 왼쪽 끝에 꿰여 있다가 쓴 만큼 오른쪽으로 미끄러지고, 다 채우면 매듭에 닿는다.
 * 글자 수를 늘 적어 두는 대신 구슬이 알려 주고, 숫자는 얼마 남지 않았을 때만 나온다.
 */
@Composable
private fun NoteThread(length: Int, color: BeadColor, modifier: Modifier = Modifier) {
    val sprites = rememberBeadSprites()
    val thread = HistoryThread.now
    val written = length.toFloat() / BeadDrop.NOTE_MAX_LENGTH
    val slid by animateFloatAsState(
        targetValue = written,
        animationSpec = spring(dampingRatio = SLIDE_BOUNCE, stiffness = Spring.StiffnessMediumLow),
        label = "noteBead",
    )
    val left by animateFloatAsState(if (length >= COUNT_FROM) 1f else 0f, label = "noteCount")
    val count = "$length / ${BeadDrop.NOTE_MAX_LENGTH}"
    Box(modifier = modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = count }) {
        Canvas(modifier = Modifier.fillMaxWidth().height(THREAD_HEIGHT)) {
            val y = size.height / 2f
            val bead = NOTE_BEAD.toPx()
            val knot = KNOT_RADIUS.toPx()
            drawLine(thread, Offset(0f, y), Offset(size.width - knot, y), strokeWidth = 1.dp.toPx())
            drawCircle(thread, radius = knot, center = Offset(size.width - knot, y))
            val x = bead / 2f + (size.width - bead) * slid.coerceIn(0f, 1f)
            drawBead(sprites, color, Offset(x, y), bead)
        }
        Text(
            text = count,
            style = MaterialTheme.typography.labelSmall,
            color = QuietInk.now,
            modifier = Modifier.align(Alignment.TopEnd).padding(top = THREAD_HEIGHT).graphicsLayer { alpha = left },
        )
    }
}

private const val DATE_SKELETON = "MMMMd"
private const val DATE_TIME_SEPARATOR = " · "

/** 남은 글자가 열 자쯤일 때부터 숫자를 보인다. */
private const val COUNT_FROM = BeadDrop.NOTE_MAX_LENGTH - 12
private const val SLIDE_BOUNCE = 0.75f
private val NOTE_BEAD = 26.dp
private val THREAD_HEIGHT = 34.dp
private val KNOT_RADIUS = 2.dp

/** 두 줄 높이. 짧은 글과 긴 글에서 시트 높이가 달라지지 않는다. */
private val NOTE_MIN_HEIGHT = 64.dp

/** 완성 병과 기록 화면에서 메모를 보일 때와 같은 글꼴로, 더 크게 쓴다. */
private val WritingStyle = NoteStyle.copy(fontSize = 22.textDp, lineHeight = 32.textDp)
