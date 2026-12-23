package com.habittracker.bitra.feature.habitdetail

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.habittracker.bitra.core.designsystem.component.BeadDot
import com.habittracker.bitra.core.designsystem.component.BitraButton
import com.habittracker.bitra.core.designsystem.component.BitraSheet
import com.habittracker.bitra.core.designsystem.component.BitraWalnut
import com.habittracker.bitra.core.designsystem.theme.GowunDodum
import com.habittracker.bitra.core.model.BeadColor
import com.habittracker.bitra.core.model.BeadDrop
import kotlinx.coroutines.launch
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/**
 * 구슬 한 알에 메모를 쓰는 시트 (2026-12-22, 가운데 팝업을 바꿈). 어느 구슬인지 머리에 보이고, 그 아래 종이에 바로 쓴다.
 * 나중에 완성한 병에서 꺼내 보는 종이 조각([PaperSlip])과 같은 종이·글꼴·가운데 정렬이라, 쓰는 그대로 남는다.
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

/** 지금 메모를 쓰는 구슬. 창이 닫혀 있거나 구슬이 없어졌으면 null. */
internal val HabitDetailState.notedBead: NotedBead?
    get() {
        val index = drops.indexOfFirst { it.id == noteEditor?.beadId }
        if (index < 0) return null
        val inJar = index % jarSize.beads
        val drop = drops[index]
        return NotedBead(
            ordinal = inJar + 1,
            color = shared?.owner(drop)?.color ?: beadStyle.colorAt(inJar),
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
        NotePaper(modifier = Modifier.padding(top = 20.dp).fillMaxWidth()) {
            Column(modifier = Modifier.padding(start = 20.dp, end = 16.dp, top = 20.dp, bottom = 12.dp)) {
                NoteField(
                    text = form.text,
                    onType = onType,
                    onDone = { if (canSave) onSave() },
                    modifier = Modifier.focusRequester(focusRequester),
                )
                Text(
                    text = "${form.text.length} / ${BeadDrop.NOTE_MAX_LENGTH}",
                    style = MaterialTheme.typography.labelSmall,
                    color = PaperInk.copy(alpha = COUNT_ALPHA),
                    modifier = Modifier.align(Alignment.End).padding(top = 8.dp),
                )
            }
        }
        BitraButton(
            // 있던 메모를 비우면 저장이 곧 지우기다. 안내 글 대신 버튼이 그렇게 말한다
            text = stringResource(if (removes) R.string.habit_detail_note_remove else R.string.habit_detail_note_save),
            onClick = onSave,
            enabled = canSave,
            containerColor = BitraWalnut,
            contentColor = Color.White,
            modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
        )
    }
}

/** 어느 구슬인지: 구슬 사진, "4번째 구슬", 담은 날짜와 시각. */
@Composable
private fun BeadHeading(bead: NotedBead, modifier: Modifier = Modifier) {
    val locale = LocalConfiguration.current.locales[0]
    val date = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, DATE_SKELETON), locale)
    }
    val time = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, TIME_SKELETON), locale)
    }
    val suffixes = stringArrayResource(R.array.habit_detail_ordinal_suffixes)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier,
    ) {
        BeadDot(color = bead.color, size = 32.dp)
        Column {
            Text(
                text = stringResource(
                    R.string.habit_detail_callout,
                    "${bead.ordinal}${suffixes[ordinalSuffixIndex(bead.ordinal)]}",
                ),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = date.format(bead.at) + DATE_TIME_SEPARATOR + time.format(bead.at),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

/** 종이 가운데에 쓰는 칸. 길어지면 줄이 바뀌며 종이가 함께 길어진다. */
@Composable
private fun NoteField(
    text: String,
    onType: (String) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = TextStyle(
        fontFamily = GowunDodum,
        fontSize = NOTE_TEXT,
        lineHeight = NOTE_LINE,
        textAlign = TextAlign.Center,
        color = PaperInk,
    )
    BasicTextField(
        value = text,
        // 한 줄 메모라 붙여 넣은 줄바꿈은 띄어쓰기로 편다
        onValueChange = { onType(it.replace('\n', ' ')) },
        textStyle = style,
        cursorBrush = SolidColor(BitraWalnut),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        modifier = modifier.fillMaxWidth(),
        decorationBox = { inner ->
            Box(contentAlignment = Alignment.Center, modifier = Modifier.heightIn(min = NOTE_MIN_HEIGHT)) {
                if (text.isEmpty()) {
                    Text(
                        text = stringResource(R.string.habit_detail_note_placeholder),
                        style = style,
                        color = PaperInk.copy(alpha = HINT_ALPHA),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                inner()
            }
        },
    )
}

private const val DATE_SKELETON = "MMMMd"
private const val TIME_SKELETON = "jm"
private const val DATE_TIME_SEPARATOR = " · "
private const val HINT_ALPHA = 0.45f
private const val COUNT_ALPHA = 0.6f
private val NOTE_TEXT = 18.sp
private val NOTE_LINE = 28.sp

/** 두 줄 높이보다 조금 넉넉하게. */
private val NOTE_MIN_HEIGHT = 64.dp
