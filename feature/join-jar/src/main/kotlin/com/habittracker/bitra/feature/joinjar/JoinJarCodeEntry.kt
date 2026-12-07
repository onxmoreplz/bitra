package com.habittracker.bitra.feature.joinjar

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
    Column(modifier = modifier.fillMaxWidth()) {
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
                .semantics { contentDescription = state.code.toList().joinToString(" ") },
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
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(width = 46.dp, height = 58.dp)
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
