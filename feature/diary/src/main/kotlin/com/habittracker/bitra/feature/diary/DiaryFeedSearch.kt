package com.habittracker.bitra.feature.diary

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraWalnut

/** 지난 글에서 낱말을 찾는 한 줄. 적은 글은 여기서 들고 있어 한글을 조합하는 동안 끊기지 않는다. */
@Composable
internal fun SearchField(query: String, onSearch: (String) -> Unit, modifier: Modifier = Modifier) {
    var text by rememberSaveable { mutableStateOf(query) }
    val focus = LocalFocusManager.current
    fun search(next: String) {
        text = next.take(DiaryFeedReducer.MAX_QUERY)
        onSearch(text)
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .height(FieldHeight)
            .background(FieldFill, RoundedCornerShape(FieldCorner))
            .padding(start = FieldPadding),
    ) {
        BasicTextField(
            value = text,
            onValueChange = ::search,
            singleLine = true,
            textStyle = PageText.copy(color = PressInk),
            cursorBrush = SolidColor(BitraWalnut),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
            modifier = Modifier.weight(1f),
            decorationBox = { inner ->
                if (text.isEmpty()) {
                    Text(text = stringResource(R.string.diary_search_hint), style = PageText, color = PressSoft)
                }
                inner()
            },
        )
        if (text.isNotEmpty()) ClearLink(onClick = { search("") })
    }
}

@Composable
private fun ClearLink(onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .height(FieldHeight)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = FieldPadding),
    ) {
        Text(
            text = stringResource(R.string.diary_search_clear),
            style = MaterialTheme.typography.labelMedium,
            color = WalnutInk,
        )
    }
}

/**
 * 목록에 보일 글. 찾는 말이 있으면 그 말의 글자색을 바꾸고 형광펜을 긋고, 그 말이 글 한참 뒤에 있으면 조금 앞에서부터 잘라 보여
 * 몇 줄만 보이는 목록에서도 왜 찾아졌는지 알 수 있게 한다.
 */
internal fun foundText(body: String, query: String): AnnotatedString {
    val word = query.trim()
    val first = if (word.isEmpty()) -1 else body.indexOf(word, ignoreCase = true)
    if (first < 0) return AnnotatedString(body)
    val shown = if (first <= FAR_INTO) body else "…" + leadIn(body, first) + body.substring(first)
    return buildAnnotatedString {
        append(shown)
        var at = shown.indexOf(word, ignoreCase = true)
        while (at >= 0) {
            addStyle(SpanStyle(color = FoundInk, background = Marker), at, at + word.length)
            at = shown.indexOf(word, startIndex = at + word.length, ignoreCase = true)
        }
    }
}

/** 찾은 말 바로 앞의 글 조금. 문장 부호나 반만 남은 이모지로 시작하지 않게 글자가 나올 때까지 버린다. */
private fun leadIn(body: String, first: Int): String =
    body.substring(first - LEAD_IN, first).dropWhile { !it.isLetterOrDigit() }

private val FieldHeight = 44.dp
private val FieldCorner = 12.dp
private val FieldPadding = 14.dp
private val FieldFill = Color(0xFFF6F4F1)
private val Marker = Color(0xFFF3E3C3)

/** 찾은 말의 글자색: 본문 먹색과 바로 구분되는 짙은 벽돌색. */
private val FoundInk = Color(0xFFA63A12)

/** 찾은 말이 글의 이 글자 수보다 뒤에 있으면 앞을 줄인다. */
private const val FAR_INTO = 90
private const val LEAD_IN = 30
