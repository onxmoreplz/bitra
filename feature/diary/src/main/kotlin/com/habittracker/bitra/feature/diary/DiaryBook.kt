package com.habittracker.bitra.feature.diary

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.habittracker.bitra.core.designsystem.theme.GowunDodum
import java.time.LocalDate
import kotlin.math.roundToInt

/**
 * 줄 노트의 오른쪽 한 쪽 (2026-12-22 사진 시안): 달력과 같은 질감의 밝은 종이에 가는 줄, 둥근 모서리, 가름끈. 표지는 메인 화면
 * 다이어리와 같은 고동색 리넨이다. 목록과 글 화면이 같이 쓴다. 왼쪽 쪽은 화면 밖으로 이어지므로 화면 왼쪽 끝에 붙여 놓고, 넓은 화면에서는
 * [PageMaxWidth] 까지만 키운다. 첫 줄은 날짜, 그 아래 줄들은 글이 스크롤한 만큼([scrolled]) 함께 움직인다.
 * 높이는 부르는 쪽이 정하고, 책장 가운데를 위아래로 이어 붙여 맞춘다. 맨 아래 [footer] 높이에는 줄을 긋지 않는다.
 */
@Composable
internal fun BookPage(
    modifier: Modifier = Modifier,
    scrolled: () -> Int = { 0 },
    footer: Dp = 0.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val image = ImageBitmap.imageResource(R.drawable.diary_book_page)
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val width = minOf(maxWidth, PageMaxWidth)
        val unit = width / PageWidth
        Column(
            content = content,
            modifier = Modifier
                .width(width)
                .height(maxHeight)
                .drawBehind {
                    drawPage(image)
                    drawPageRules(unit, scrolled(), footer.toPx())
                }
                .padding(
                    start = PageStart * unit,
                    end = PageEnd * unit,
                    top = PageTop * unit,
                    bottom = PageBottom * unit,
                ),
        )
    }
}

/** 휘어진 위·아래 끝은 그대로 두고, 가운데는 한 칸씩 뒤집어 이어 붙인다. 늘이면 종이 결이 번진다. */
private fun DrawScope.drawPage(image: ImageBitmap) {
    val unit = size.width / image.width
    val source = (image.width * END_FRACTION).roundToInt()
    val shown = (source * unit).roundToInt()
    val tileSource = image.height - source * 2
    val tile = (tileSource * unit).roundToInt()
    val bottom = size.height.roundToInt() - shown
    val width = size.width.roundToInt()
    fun slice(from: Int, count: Int, y: Int, height: Int) = drawImage(
        image = image,
        srcOffset = IntOffset(0, from),
        srcSize = IntSize(image.width, count),
        dstOffset = IntOffset(0, y),
        dstSize = IntSize(width, height),
        filterQuality = FilterQuality.Medium,
    )
    clipRect(top = shown.toFloat(), bottom = bottom.toFloat()) {
        var y = shown
        var flip = false
        while (y < bottom) {
            val middle = center.copy(y = y + tile / 2f)
            scale(scaleX = 1f, scaleY = if (flip) -1f else 1f, pivot = middle) { slice(source, tileSource, y, tile) }
            y += tile
            flip = !flip
        }
    }
    slice(from = 0, count = source, y = 0, height = shown)
    slice(from = image.height - source, count = source, y = bottom, height = shown)
}

/** 책장의 줄. 날짜 줄은 그대로 있고, 본문 줄은 글과 함께 스크롤한다. 왼쪽 쪽의 줄도 책등에서 이어진다. */
private fun DrawScope.drawPageRules(unit: Float, scrolled: Int, footer: Float) {
    val line = PageText.lineHeight.toPx()
    val top = PageTop.toPx() * unit
    val spine = PageSpine.toPx() * unit
    val reach = PageReach.toPx() * unit
    fun rule(y: Float) {
        drawPageRule(y, spine, reach, PAGE_CM)
        drawPageRule(y, spine, -reach, PAGE_CM)
    }
    rule(top + line * RULE_IN_LINE)
    val last = size.height - PageBottom.toPx() * unit - footer
    // 위로 넘어간 줄만 자른다. 아래를 자르면 책등 쪽으로 휜 마지막 줄이 끊긴다
    clipRect(top = top + line) {
        var y = top + line * (1 + RULE_IN_LINE) - scrolled % line
        while (y < last) {
            rule(y)
            y += line
        }
    }
}

/** 책에 쓴 글: 고운돋움. 줄 높이가 일정해 종이의 줄과 맞는다. */
internal val PageText = TextStyle(
    fontFamily = GowunDodum,
    fontSize = 16.sp,
    lineHeight = 30.sp,
    lineBreak = LineBreak.Simple,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
)

// 그림에서 잰 치수. `scripts/diary/render_diary_desk.py` 가 출력하는 값과 같다.
private val PageWidth = 412.dp
private val PageMaxWidth = 560.dp
private val PageStart = 62.dp
private val PageEnd = 52.dp
private val PageTop = 34.dp
private val PageBottom = 54.dp
private val PageSpine = 30.dp
private val PageReach = 348.2.dp
private const val PAGE_CM = 10.55f

/** 종이의 첫 줄 오른쪽 위 모서리에 적은 날짜. 글을 넘겨도 이 자리에 있다. */
@Composable
internal fun PageDate(date: LocalDate) {
    Text(
        text = rememberLongDate(date),
        style = PageText,
        color = PressInk,
        textAlign = TextAlign.End,
        maxLines = 1,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** 그대로 두는 위·아래 끝의 높이 = 그림 폭의 22% (90dp). */
private const val END_FRACTION = 0.22f
