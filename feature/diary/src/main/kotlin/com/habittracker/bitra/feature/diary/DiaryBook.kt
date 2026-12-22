package com.habittracker.bitra.feature.diary

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.habittracker.bitra.core.designsystem.theme.GowunDodum
import kotlin.math.roundToInt

/**
 * 목록 화면의 펼친 다이어리 (2026-12-22 사진 시안): 메인 화면 다이어리와 같은 고동색 리넨 표지, 책등으로 말려 드는 두 쪽,
 * 양옆의 낱장 겹, 가름끈. 글은 [left] 쪽에서 시작해 [right] 쪽으로 이어진다. 책 크기가 정해져 있어 좁은 기기에서는 통째로 줄인다.
 */
@Composable
internal fun OpenBook(
    left: @Composable ColumnScope.() -> Unit,
    right: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
    fit: Float = 1f,
) {
    val image = ImageBitmap.imageResource(R.drawable.diary_book_open)
    BoxWithConstraints(contentAlignment = Alignment.TopCenter, modifier = modifier.fillMaxWidth()) {
        val scale = (maxWidth / BookWidth).coerceAtMost(1f) * fit
        val base = LocalDensity.current
        val density = Density(base.density * scale, base.fontScale.coerceAtMost(MAX_PAPER_FONT_SCALE))
        CompositionLocalProvider(LocalDensity provides density) {
            Box(
                modifier = Modifier.size(BookWidth, BookHeight).drawBehind {
                    drawImage(
                        image = image,
                        dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                        filterQuality = FilterQuality.Medium,
                    )
                },
            ) {
                val page = Modifier.size(LeafWidth, LeafHeight)
                Column(modifier = Modifier.offset(LeftLeaf, LeafTop).then(page), content = left)
                Column(modifier = Modifier.offset(RightLeaf, LeafTop).then(page), content = right)
            }
        }
    }
}

/**
 * 글 화면에서 가까이 들여다본 오른쪽 쪽. 왼쪽 쪽은 화면 밖으로 이어지므로 화면 왼쪽 끝에 붙여 놓고, 넓은 화면에서는
 * [PageMaxWidth] 까지만 키운다. 높이는 부르는 쪽이 정하고, 책장 가운데를 위아래로 이어 붙여 맞춘다.
 */
@Composable
internal fun BookPage(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val image = ImageBitmap.imageResource(R.drawable.diary_book_page)
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val width = minOf(maxWidth, PageMaxWidth)
        val unit = width / PageWidth
        Column(
            content = content,
            modifier = Modifier
                .width(width)
                .height(maxHeight)
                .drawBehind { drawPage(image) }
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

/** 책에 쓴 글: 고운돋움, 줄 높이가 일정하다. 두 쪽으로 나눌 때 줄이 같은 곳에서 끊기도록 앞에서부터 채운다. */
internal val PageText = TextStyle(
    fontFamily = GowunDodum,
    fontSize = 16.sp,
    lineHeight = 30.sp,
    lineBreak = LineBreak.Simple,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
)

/** 펼친 책의 작은 글. */
internal val LeafText = PageText.copy(fontSize = 14.sp, lineHeight = 24.sp)

// 그림에서 잰 치수. `scripts/diary/render_diary_desk.py` 가 출력하는 값과 같다.
internal val BookWidth = 404.dp
internal val BookHeight = 314.dp
private val LeftLeaf = 45.dp
private val RightLeaf = 228.dp
private val LeafTop = 26.dp
internal val LeafWidth = 132.dp
private val LeafHeight = 222.dp
private val PageWidth = 412.dp
private val PageMaxWidth = 560.dp
private val PageStart = 62.dp
private val PageEnd = 52.dp
private val PageTop = 32.dp
private val PageBottom = 60.dp

/** 그대로 두는 위·아래 끝의 높이 = 그림 폭의 22% (90dp). */
private const val END_FRACTION = 0.22f
