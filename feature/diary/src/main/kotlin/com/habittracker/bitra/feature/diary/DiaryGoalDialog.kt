package com.habittracker.bitra.feature.diary

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.habittracker.bitra.core.designsystem.component.BitraButton
import com.habittracker.bitra.core.designsystem.component.BitraButtonInk
import com.habittracker.bitra.core.designsystem.component.BitraSecondaryButton
import com.habittracker.bitra.core.designsystem.component.BitraWalnut
import com.habittracker.bitra.core.designsystem.component.Lamp
import com.habittracker.bitra.core.designsystem.component.MAX_CONTENT_WIDTH_DP
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.component.buttonWidth
import com.habittracker.bitra.core.designsystem.component.paperLit
import com.habittracker.bitra.core.designsystem.component.rememberCloseUpLight
import com.habittracker.bitra.core.designsystem.theme.DaylightTheme
import com.habittracker.bitra.core.designsystem.theme.isNight
import com.habittracker.bitra.core.model.DayPart
import com.habittracker.bitra.core.model.DiaryGoals
import java.time.format.TextStyle
import java.util.Locale

/**
 * 목표 고치기 창 (2026-12-17, 기본 Material 창을 갈아엎음): 크림 종이 한 장에 책갈피가 걸려 있다.
 * 세리프 제목 "12월 목표", 한 줄 안내, 공책 줄 위에 쓰는 한 줄 입력(고운돋움)과 글자 수, 아래에 "닫기" 글자와 호두색 "저장".
 * 빈 글로 저장하면 목표를 지운다. 열리면 바로 쓸 수 있게 입력칸에 포커스를 준다.
 */
@Composable
internal fun GoalPaperDialog(
    edit: GoalEdit,
    onTextChange: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        GoalPaper(edit = edit, onTextChange = onTextChange, onSave = onSave, onDismiss = onDismiss)
    }
}

/** 창의 내용. 밤에는 등 아래에 놓인 종이라 글자까지 함께 가라앉고 글자색은 바뀌지 않는다 (2026-12-28). */
@Composable
internal fun GoalPaper(
    edit: GoalEdit,
    onTextChange: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = Locale.getDefault()
    val monthName = remember(edit.month, locale) { edit.month.month.getDisplayName(TextStyle.FULL, locale) }
    val light = rememberCloseUpLight(if (MaterialTheme.colorScheme.isNight) DayPart.NIGHT else null)
    DaylightTheme {
        Box(
            modifier = modifier
                .widthIn(max = MAX_CONTENT_WIDTH_DP.dp)
                .fillMaxWidth()
                .paperLit(light) { Lamp(center = Offset(size.width / 2f, 0f), radius = size.width) }
                .padding(horizontal = DialogSide),
        ) {
            Surface(
                shape = PaperShape,
                color = PaperCream,
                border = BorderStroke(width = 1.dp, color = PaperEdge),
                shadowElevation = PaperElevation,
                modifier = Modifier.fillMaxWidth().padding(top = RibbonOverhangSpace),
            ) {
                Column(
                    modifier = Modifier.padding(start = PaperPadding, end = PaperPadding, top = 26.dp, bottom = 18.dp),
                ) {
                    Text(
                        text = stringResource(R.string.diary_goal_month, monthName),
                        style = MaterialTheme.typography.titleLarge,
                        color = BitraButtonInk,
                        modifier = Modifier.padding(end = TitleEnd),
                    )
                    Text(
                        text = stringResource(R.string.diary_goal_dialog_sub),
                        style = MaterialTheme.typography.bodySmall,
                        color = HintInk,
                        modifier = Modifier.padding(top = 6.dp, end = TitleEnd),
                    )
                    GoalLine(
                        text = edit.text,
                        onTextChange = onTextChange,
                        onDone = onSave,
                        modifier = Modifier.padding(top = 22.dp),
                    )
                    GoalActions(onSave = onSave, onDismiss = onDismiss, modifier = Modifier.padding(top = 20.dp))
                }
            }
            Ribbon(modifier = Modifier.align(Alignment.TopEnd).padding(end = RibbonSide))
        }
    }
}

/** 공책 줄 위의 한 줄 입력과 오른쪽 아래 글자 수. */
@Composable
private fun GoalLine(
    text: String,
    onTextChange: (String) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Column(modifier = modifier.fillMaxWidth()) {
        BasicTextField(
            value = text,
            onValueChange = { onTextChange(it.take(DiaryGoals.MAX_LENGTH)) },
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onBackground),
            cursorBrush = SolidColor(BitraWalnut),
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            decorationBox = { inner ->
                Box(modifier = Modifier.padding(vertical = 8.dp)) {
                    if (text.isEmpty()) {
                        Text(
                            text = stringResource(R.string.diary_goal_hint_month),
                            style = MaterialTheme.typography.bodyLarge,
                            color = HintInk.copy(alpha = HINT_ALPHA),
                        )
                    }
                    inner()
                }
            },
            modifier = Modifier.fillMaxWidth().focusRequester(focus),
        )
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(NotebookLine))
        Text(
            text = stringResource(R.string.diary_goal_count, text.length, DiaryGoals.MAX_LENGTH),
            style = MaterialTheme.typography.labelSmall,
            color = HintInk,
            modifier = Modifier.align(Alignment.End).padding(top = 6.dp),
        )
    }
}

@Composable
private fun GoalActions(onSave: () -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.buttonWidth(),
    ) {
        BitraSecondaryButton(
            text = stringResource(R.string.diary_goal_cancel),
            onClick = onDismiss,
            modifier = Modifier.weight(1f),
        )
        BitraButton(
            text = stringResource(R.string.diary_goal_save),
            onClick = onSave,
            modifier = Modifier.weight(1f),
        )
    }
}

private val PaperShape = RoundedCornerShape(22.dp)
private val PaperElevation = 10.dp
private val PaperPadding = 24.dp
private val DialogSide = 28.dp
private val TitleEnd = 48.dp
private val RibbonSide = 22.dp
/** 책갈피가 종이 위로 넘어오는 만큼 종이를 내린다. */
private val RibbonOverhangSpace = 7.dp
private val NotebookLine = Color(0xFFE2D5C3)
private const val HINT_ALPHA = 0.7f
