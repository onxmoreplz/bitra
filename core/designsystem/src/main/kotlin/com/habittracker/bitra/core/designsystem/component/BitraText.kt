package com.habittracker.bitra.core.designsystem.component

import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isSpecified
import com.habittracker.bitra.core.designsystem.theme.BitraLineBreak

/**
 * 앱의 모든 글 (CMP-07, 2026-12-28). Material 의 `Text` 와 같지만 줄을 이렇게 나눈다.
 *
 * - 한국어는 어절 안에서 끊지 않는다. 기기에 맡기면([LineBreak.WordBreak.Phrase]) Android 14 이하에서 "로그인 / 할" 처럼 끊긴다.
 *   그래서 어절 안의 글자를 보이지 않는 이음 글자로 묶는다 ([keepWords]). 읽어 주는 글(TalkBack)은 원래 글 그대로다.
 * - 일본어도 어절처럼 묶는다. 중국어는 어디서나 끊는 것이 보통이라 그대로 둔다.
 * - 여러 줄이면 줄 길이를 고르게 해서 마지막 줄에 한두 낱말만 남지 않게 한다.
 */
@Composable
fun Text(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    style: TextStyle = LocalTextStyle.current,
) {
    val joined = remember(text, maxLines, softWrap) { if (maxLines > 1 && softWrap) text.keepWords() else text }
    val isJoined = joined.length != text.length
    val spacing = if (letterSpacing.isSpecified) letterSpacing else style.letterSpacing
    androidx.compose.material3.Text(
        text = joined,
        modifier = if (isJoined) modifier.clearAndSetSemantics { this.text = AnnotatedString(text) } else modifier,
        color = color,
        fontSize = fontSize,
        fontWeight = fontWeight,
        fontFamily = fontFamily,
        // 자간은 이음 글자에도 붙는다. 글자마다 이음 글자가 하나씩 있으니 반으로 나눈다
        letterSpacing = if (isJoined && spacing.isSpecified) spacing / 2 else letterSpacing,
        textDecoration = textDecoration,
        textAlign = textAlign,
        lineHeight = lineHeight,
        overflow = overflow,
        softWrap = softWrap,
        maxLines = maxLines,
        minLines = minLines,
        onTextLayout = onTextLayout,
        style = style.balanced(),
    )
}

/** 일부만 다르게 꾸미거나 누를 수 있는 글. 꾸밈의 자리가 어긋나지 않게 이음 글자는 넣지 않고, 어절 지키기는 기기에 맡긴다. */
@Composable
fun Text(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = TextOverflow.Clip,
    maxLines: Int = Int.MAX_VALUE,
    onTextLayout: (TextLayoutResult) -> Unit = {},
    style: TextStyle = LocalTextStyle.current,
) {
    androidx.compose.material3.Text(
        text = text,
        modifier = modifier,
        color = color,
        textAlign = textAlign,
        overflow = overflow,
        maxLines = maxLines,
        onTextLayout = onTextLayout,
        style = style.balanced(),
    )
}

/** 줄바꿈을 따로 정한 글(다이어리 본문 등)은 그대로 둔다. */
private fun TextStyle.balanced(): TextStyle = if (lineBreak == BitraLineBreak) copy(lineBreak = Balanced) else this

private val Balanced = BitraLineBreak.copy(strategy = LineBreak.Strategy.Balanced)

/**
 * 한글이 닿은 자리마다 줄이 끊기지 않는 폭 없는 글자를 넣는다: "1개에" → 한 덩어리. 일본어는 [insideJapanesePhrase] 를 따른다.
 * 낱말 잇기 글자(U+2060) 대신 U+FEFF 를 쓴다. 줄바꿈에서 같은 뜻이고, 안드로이드가 글꼴에 없어도 되는 글자로 다룬다.
 */
internal fun String.keepWords(): String {
    val staysTogether: (Int) -> Boolean = when {
        any { it.isHangul() } -> this::insideKoreanWord
        any { it.isKana() } -> this::insideJapanesePhrase
        else -> return this
    }
    return buildString(length * 2) {
        this@keepWords.forEachIndexed { i, char ->
            if (i > 0 && staysTogether(i)) append(WORD_JOINER)
            append(char)
        }
    }
}

/** [i] 번째 글자와 그 앞 글자가 한 어절인지. */
private fun String.insideKoreanWord(i: Int): Boolean {
    val before = this[i - 1]
    val insideWord = !before.isWhitespace() && !this[i].isWhitespace()
    return insideWord && (this[i].isHangul() || before.isHangul())
}

/**
 * 일본어는 띄어쓰기가 없어 "メニ / ュー" 처럼 낱말 가운데가 끊긴다 (2026-12-29 캡처에서 발견). 조사와 어미는 히라가나이므로,
 * 히라가나 다음에 한자·가타카나·라틴 글자가 오는 자리와 문장부호 뒤에서만 끊는다: "招待してくれた / 人から / 届いた".
 * 낱말 앞에 붙는 お·ご 뒤에서는 끊지 않는다.
 */
private fun String.insideJapanesePhrase(i: Int): Boolean {
    val before = this[i - 1]
    val char = this[i]
    val prefix = before in "おご" && getOrNull(i - 2)?.isHiragana() != true
    return when {
        before.isWhitespace() || char.isWhitespace() -> false
        char in CLOSING || before in OPENING -> true
        before in CLOSING -> false
        else -> !before.isHiragana() || char.isHiragana() || prefix
    }
}

private const val CLOSING = "、。！？）」』：…"
private const val OPENING = "（「『"

private fun Char.isHiragana(): Boolean = this in 'ぁ'..'ゟ'

private fun Char.isKana(): Boolean = this in 'ぁ'..'ヿ'

private fun Char.isHangul(): Boolean = this in '가'..'힣'

internal const val WORD_JOINER = '\uFEFF'
