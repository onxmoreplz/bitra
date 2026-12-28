package com.habittracker.bitra.feature.diary

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.isUnfolded
import com.habittracker.bitra.core.designsystem.component.pageLit
import com.habittracker.bitra.core.designsystem.theme.DaylightTheme
import com.habittracker.bitra.core.designsystem.theme.GowunDodum
import com.habittracker.bitra.core.designsystem.theme.textDp
import kotlin.math.roundToInt

/**
 * 다이어리의 모든 화면이 놓이는 종이 (2026-12-28 사용자 선택 "책 한 쪽"). 폰에서는 평평한 한 장이다: 왼쪽 끝의 골 그늘은
 * 뺐다 (2026-12-29 사용자 요청). 책이 접히는 골은 펼친 폴드·태블릿에서만 보인다: 왼쪽 끝에, [spread] 면 가운데에.
 * 줄을 긋지 않고 소품을 두지 않는다. 볕의 그늘도 펼친 화면에만 진다.
 * 종이는 화면에 붙어 있어 글이 스크롤되거나 키보드가 올라와도 움직이지 않는다. 밤에도 등 아래의 종이라 적힌 글자색 그대로다.
 */
@Composable
internal fun PaperScreen(
    light: RoomLight,
    modifier: Modifier = Modifier,
    spread: Boolean = false,
    content: @Composable () -> Unit,
) {
    val curl = if (isUnfolded() && !spread) PageCurl else 0.dp
    val paper = ImageBitmap.imageResource(
        when {
            spread -> R.drawable.diary_page_spread
            curl > 0.dp -> R.drawable.diary_page_fold
            else -> R.drawable.diary_page
        },
    )
    DaylightTheme {
        DiaryTypography {
            Surface(color = PaperFill, contentColor = PressInk, modifier = modifier.fillMaxSize().pageLit(light)) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawBehind { drawPaper(paper, curl) }
                        .padding(start = if (curl > 0.dp) GutterRoom else 0.dp),
                ) { content() }
            }
        }
    }
}

/** 왼쪽 끝의 골과 그 옆의 휘어진 곳([curlWidth])은 폭을 지키고, 나머지 고른 면만 화면에 맞춰 늘인다. */
private fun DrawScope.drawPaper(paper: ImageBitmap, curlWidth: Dp) {
    val width = size.width.roundToInt()
    val height = size.height.roundToInt()
    val curlSource = (paper.width * (curlWidth / PaperWidth)).roundToInt()
    val curl = curlWidth.roundToPx()
    fun slice(from: Int, count: Int, x: Int, shown: Int) = drawImage(
        image = paper,
        srcOffset = IntOffset(from, 0),
        srcSize = IntSize(count, paper.height),
        dstOffset = IntOffset(x, 0),
        dstSize = IntSize(shown, height),
        filterQuality = FilterQuality.Medium,
    )
    if (curl > 0) slice(from = 0, count = curlSource, x = 0, shown = curl)
    slice(from = curlSource, count = paper.width - curlSource, x = curl, shown = width - curl)
}

/** 종이에 인쇄된 가는 선. 달력과 글, 글과 글 사이에 하나씩만 둔다. */
@Composable
internal fun PaperLine(modifier: Modifier = Modifier) {
    HorizontalDivider(thickness = LineWidth, color = LineInk, modifier = modifier)
}

/** 한 쪽의 글이 놓이는 폭. */
internal fun Modifier.pageSides(): Modifier = padding(horizontal = PageSide)

internal val PageSide = 28.dp

/** 종이에 쓴 글: 고운돋움. */
internal val PageText = TextStyle(
    fontFamily = GowunDodum,
    fontSize = 17.textDp,
    lineHeight = 31.textDp,
    lineBreak = LineBreak.Simple,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
)

/** 여러 글을 훑어보는 곳(모아보기, 펼친 화면의 왼쪽 쪽)의 글. */
internal val PageSmallText = PageText.copy(fontSize = 15.textDp, lineHeight = 26.textDp)

internal val PressInk = Color(0xFF3B3733)
internal val PressSoft = Color(0xFF77716A)

/** 누를 수 없는 날. 읽을 수는 있어야 한다. */
internal val PressFaint = Color(0xFFAAA196)
private val PaperFill = Color(0xFFF1EEE9)
private val LineInk = Color(0xFFC9BFB1)
private val LineWidth = 0.8.dp

/** 왼쪽 끝에 골이 보일 때 글이 비켜서는 폭. */
private val GutterRoom = 14.dp

/** 골이 있는 한 쪽 그림의 폭과, 그 왼쪽에서 늘이지 않는 폭. `scripts/diary/render_diary_page.py` 의 치수와 같다. */
private val PaperWidth = 412.dp
private val PageCurl = 72.dp
