package com.habittracker.bitra.feature.diary

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraAccent
import com.habittracker.bitra.core.designsystem.component.BitraTextButton
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.theme.DayNight
import com.habittracker.bitra.core.designsystem.theme.NightTones

/**
 * 지난 글에서 낱말을 찾는 한 줄. 상자 없이 가는 선 위에 쓰고, 열면 바로 키보드가 뜬다.
 * 적은 글은 여기서 들고 있어 한글을 조합하는 동안 끊기지 않는다.
 */
@Composable
internal fun SearchField(query: String, onSearch: (String) -> Unit, modifier: Modifier = Modifier) {
    var text by rememberSaveable { mutableStateOf(query) }
    val focus = LocalFocusManager.current
    val line = PressSoft
    val field = remember { FocusRequester() }
    // 찾은 글을 열었다 돌아왔을 때는 키보드를 다시 띄우지 않는다
    var opened by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!opened && query.isEmpty()) field.requestFocus()
        opened = true
    }
    fun search(next: String) {
        text = next.take(DiaryFeedReducer.MAX_QUERY)
        onSearch(text)
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .height(FieldHeight)
            .drawBehind {
                val y = size.height - FieldLine.toPx() / 2
                drawLine(line, Offset(0f, y), Offset(size.width, y), FieldLine.toPx())
            },
    ) {
        BasicTextField(
            value = text,
            onValueChange = ::search,
            singleLine = true,
            textStyle = PageSmallText.copy(color = PressInk),
            cursorBrush = SolidColor(BitraAccent.now),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
            modifier = Modifier.weight(1f).focusRequester(field),
            decorationBox = { inner ->
                if (text.isEmpty()) {
                    Text(text = stringResource(R.string.diary_search_hint), style = PageSmallText, color = PressSoft)
                }
                inner()
            },
        )
        if (text.isNotEmpty()) ClearLink(onClick = { search("") })
    }
}

@Composable
private fun ClearLink(onClick: () -> Unit) {
    BitraTextButton(
        text = stringResource(R.string.diary_search_clear),
        onClick = onClick,
        compact = true,
        modifier = Modifier.height(FieldHeight).padding(horizontal = ClearSide),
    )
}

/**
 * 목록에 보일 글. 찾는 말이 있으면 그 말의 글자색을 바꾸고, 그 말이 글 한참 뒤에 있으면 조금 앞에서부터 잘라 보여
 * 몇 줄만 보이는 목록에서도 왜 찾아졌는지 알 수 있게 한다.
 */
internal fun foundText(body: String, query: String, found: Color = Color.Unspecified): AnnotatedString {
    val word = query.trim()
    val first = if (word.isEmpty()) -1 else body.indexOf(word, ignoreCase = true)
    if (first < 0) return AnnotatedString(body)
    val shown = if (first <= FAR_INTO) body else "…" + leadIn(body, first) + body.substring(first)
    return buildAnnotatedString {
        append(shown)
        var at = shown.indexOf(word, ignoreCase = true)
        while (at >= 0) {
            addStyle(SpanStyle(color = found), at, at + word.length)
            at = shown.indexOf(word, startIndex = at + word.length, ignoreCase = true)
        }
    }
}

/** 찾은 말 바로 앞의 글 조금. 문장 부호나 반만 남은 이모지로 시작하지 않게 글자가 나올 때까지 버린다. */
private fun leadIn(body: String, first: Int): String =
    body.substring(first - LEAD_IN, first).dropWhile { !it.isLetterOrDigit() }

private val FieldHeight = 44.dp
private val FieldLine = 0.8.dp
private val ClearSide = 4.dp

/** 찾은 말의 글자색: 본문 먹색과 바로 구분되는 짙은 벽돌색. */
internal val FoundInk = DayNight(day = Color(0xFFA63A12), night = NightTones.Clay)

/** 찾은 말이 글의 이 글자 수보다 뒤에 있으면 앞을 줄인다. */
private const val FAR_INTO = 90
private const val LEAD_IN = 30
