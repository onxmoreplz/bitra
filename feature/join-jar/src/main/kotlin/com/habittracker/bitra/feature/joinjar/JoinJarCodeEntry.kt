package com.habittracker.bitra.feature.joinjar

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraButton
import com.habittracker.bitra.core.model.InviteCode

/** 코드 입력 (시안 29). 글자 칸 여섯 개 뒤에 보이지 않는 입력칸 하나를 둔다. */
@Composable
internal fun CodeEntry(state: JoinJarState, onIntent: (JoinJarIntent) -> Unit, modifier: Modifier = Modifier) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    val label = stringResource(R.string.join_jar_code_field)
    val progress = if (state.code.isEmpty()) {
        stringResource(R.string.join_jar_code_empty)
    } else {
        stringResource(
            R.string.join_jar_code_progress,
            state.code.toList().joinToString(" "),
            state.code.length,
            InviteCode.LENGTH,
        )
    }
    Column(modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        Title(stringResource(R.string.join_jar_code_title))
        Body(stringResource(R.string.join_jar_code_body))
        BasicTextField(
            value = state.code,
            onValueChange = { onIntent(JoinJarIntent.TypeCode(it)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Characters,
                keyboardType = KeyboardType.Ascii,
                autoCorrect = false,
                imeAction = ImeAction.Go,
            ),
            keyboardActions = KeyboardActions(onGo = { onIntent(JoinJarIntent.SubmitCode) }),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 28.dp, bottom = 10.dp)
                .focusRequester(focus)
                // 글자만 읽으면 무엇을 넣는 칸인지 모른다: 이름과, 몇 글자까지 넣었는지를 함께 읽는다
                .semantics {
                    contentDescription = label
                    stateDescription = progress
                },
            decorationBox = { CodeBoxes(state.code) },
        )
        Text(
            text = stringResource(R.string.join_jar_code_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        BitraButton(
            text = stringResource(R.string.join_jar_continue),
            onClick = { onIntent(JoinJarIntent.SubmitCode) },
            enabled = state.canSubmitCode,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 22.dp),
        )
    }
}

@Composable
private fun CodeBoxes(code: String, modifier: Modifier = Modifier) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        modifier = modifier.fillMaxWidth(),
    ) {
        repeat(InviteCode.LENGTH) { index ->
            val char = code.getOrNull(index)
            // 다음에 들어갈 칸을 진하게
            val current = index == code.length
            // 큰 글씨에서는 칸이 글자를 따라 커지고, 좁은 화면에서는 여섯 칸이 함께 줄어든다
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 46.dp)
                    .heightIn(min = 58.dp)
                    .border(
                        width = if (current) 1.5.dp else 1.dp,
                        color = if (current) MaterialTheme.colorScheme.onBackground else BoxLine,
                        shape = RoundedCornerShape(12.dp),
                    ),
            ) {
                Text(text = char?.toString().orEmpty(), style = MaterialTheme.typography.headlineSmall)
            }
        }
    }
}
