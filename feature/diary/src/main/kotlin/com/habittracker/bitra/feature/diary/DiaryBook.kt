package com.habittracker.bitra.feature.diary

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.DiaryCover
import com.habittracker.bitra.core.designsystem.theme.textDp
import com.habittracker.bitra.core.designsystem.theme.GowunDodum
import kotlin.math.roundToInt

/**
 * 줄 노트의 오른쪽 한 쪽 (2026-12-22 사진 시안): 달력과 같은 질감의 밝은 종이에 가는 줄, 둥근 모서리. 표지는 메인 화면
 * 다이어리와 같은 천이고 해마다 색이 다르다([cover]). 목록 화면이 쓴다. 왼쪽 쪽은 화면 밖으로 이어지므로 화면 왼쪽 끝에 붙여 놓고, 넓은 화면에서는
 * [PageMaxWidth] 까지만 키운다. 첫 줄은 날짜다.
 * 높이는 부르는 쪽이 정하고, 책장 가운데를 위아래로 이어 붙여 맞춘다.
 */
@Composable
internal fun BookPage(
    cover: DiaryCover,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val image = ImageBitmap.imageResource(R.drawable.diary_book_page)
    val cloth = ImageBitmap.imageResource(R.drawable.diary_book_cloth)
    val dye = remember(cover) { ColorFilter.tint(cover.cloth, BlendMode.Modulate) }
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
                    drawPage(cloth, dye)
                    drawPageRules(unit)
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

/**
 * 글 화면의 노트: 종이를 더 가까이 당겨 화면을 가득 채운다 (2026-12-22 요청). 종이의 위·아래 끝은 화면 밖에 있고 양옆으로 책등과
 * 낱장 가장자리만 조금 보인다. 종이는 화면에 붙어 있어 키보드가 올라와도 움직이거나 늘어나지 않고, 글이 보이는 높이만 줄어든다.
 * [header] 는 종이 위쪽 여백에 놓이고, 그 아래 첫 줄은 날짜, 나머지 줄은 글이 스크롤한 만큼([scrolled]) 함께 움직인다.
 */
@Composable
internal fun FullPage(
    scrolled: () -> Int,
    header: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val image = ImageBitmap.imageResource(R.drawable.diary_book_page)
    BoxWithConstraints(modifier = modifier.fillMaxSize().clipToBounds()) {
        val unit = (maxWidth - SpineShown - EdgeShown) / PageReach
        val screenHeight = maxHeight
        Column(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind { drawCloseUp(image, unit) }
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical)),
        ) {
            header()
            Column(
                content = content,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .drawBehind { drawCloseUpRules(unit, scrolled(), screenHeight.toPx()) }
                    .padding(horizontal = CloseUpMargin),
            )
        }
    }
}

/** 화면보다 크게 그려 종이 끝과 표지를 화면 밖으로 내보낸다. */
private fun DrawScope.drawCloseUp(image: ImageBitmap, unit: Float) {
    // 픽셀에 딱 맞춘다. 반 픽셀에 걸치면 종이 조각이 만나는 곳에 가는 줄이 비친다
    val left = (SpineShown.toPx() - PageSpine.toPx() * unit).roundToInt()
    inset(
        left = left.toFloat(),
        top = -(PaperTopHidden.toPx() * unit).roundToInt().toFloat(),
        right = (size.width - left - PageWidth.toPx() * unit).roundToInt().toFloat(),
        bottom = -(PaperBottomHidden.toPx() * unit).roundToInt().toFloat(),
    ) { drawPage(image) }
}

/** 날짜 줄은 그대로 있고 본문 줄은 글과 함께 움직인다. 키보드에 가리는 곳까지 [height] 만큼 이어 긋는다. */
private fun DrawScope.drawCloseUpRules(unit: Float, scrolled: Int, height: Float) {
    val line = PageText.lineHeight.toPx()
    val spine = SpineShown.toPx()
    val reach = PageReach.toPx() * unit
    fun rule(y: Float) {
        drawPageRule(y, spine, reach, PAGE_CM)
        drawPageRule(y, spine, -reach, PAGE_CM)
    }
    rule(line * RULE_IN_LINE)
    clipRect(left = -spine, top = line, right = size.width + spine, bottom = height) {
        var y = line * (1 + RULE_IN_LINE) - scrolled % line
        while (y < height) {
            rule(y)
            y += line
        }
    }
}

/**
 * 휘어진 위·아래 끝은 그대로 두고, 가운데는 한 칸씩 뒤집어 이어 붙인다. 늘이면 종이 결이 번진다.
 * 표지 천만 담은 무채색 그림은 [dye] 로 물들여 그 위에 겹친다. [end] 는 그대로 두는 끝의 높이(그림 폭의 비율)다.
 */
internal fun DrawScope.drawPage(image: ImageBitmap, dye: ColorFilter? = null, end: Float = END_FRACTION) {
    val unit = size.width / image.width
    val source = (image.width * end).roundToInt()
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
        colorFilter = dye,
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

/** 책장의 줄. 왼쪽 쪽의 줄도 책등에서 이어진다. */
private fun DrawScope.drawPageRules(unit: Float) {
    val line = PageText.lineHeight.toPx()
    val spine = PageSpine.toPx() * unit
    val reach = PageReach.toPx() * unit
    val last = size.height - PageBottom.toPx() * unit
    var y = PageTop.toPx() * unit + line * RULE_IN_LINE
    while (y < last) {
        drawPageRule(y, spine, reach, PAGE_CM)
        drawPageRule(y, spine, -reach, PAGE_CM)
        y += line
    }
}

/** 책에 쓴 글: 고운돋움. 줄 높이가 일정해 종이의 줄과 맞는다. */
internal val PageText = TextStyle(
    fontFamily = GowunDodum,
    fontSize = 14.textDp,
    lineHeight = 25.textDp,
    lineBreak = LineBreak.Simple,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
)

// 그림에서 잰 치수. `scripts/diary/render_diary_desk.py` 가 출력하는 값과 같다.
private val PageWidth = 412.dp
private val PageMaxWidth = 560.dp
private val PageStart = 62.dp
private val PageEnd = 52.dp
internal val PageTop = 34.dp
internal val PageBottom = 54.dp
private val PageSpine = 30.dp
internal val PageReach = 348.2.dp
internal const val PAGE_CM = 10.55f

// 글 화면에서 종이를 당겨 볼 때: 책등과 바깥 가장자리를 이만큼만 보이고 위·아래 끝은 숨긴다
private val SpineShown = 10.dp
private val EdgeShown = 8.dp
private val CloseUpMargin = 26.dp
private val PaperTopHidden = 36.dp
private val PaperBottomHidden = 56.dp

/** 그대로 두는 위·아래 끝의 높이 = 그림 폭의 22% (90dp). */
private const val END_FRACTION = 0.22f
