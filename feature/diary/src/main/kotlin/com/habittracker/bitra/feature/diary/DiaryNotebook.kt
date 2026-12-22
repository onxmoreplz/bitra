package com.habittracker.bitra.feature.diary

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.habittracker.bitra.core.designsystem.theme.GowunDodum
import kotlin.math.roundToInt

/**
 * 글을 쓰는 노트 (2026-12-22): 메인 화면 다이어리와 같은 고동색 리넨 표지가 종이 둘레로 보이고, 오른쪽·아래에 낱장 겹,
 * 아래로 가름끈이 나온다. 그림은 [NoteWidth] 폭 그대로 두고 높이만 [content] 에 맞춘다.
 */
@Composable
internal fun DiaryNotebook(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val image = ImageBitmap.imageResource(R.drawable.diary_notebook)
    BoxWithConstraints(contentAlignment = Alignment.TopCenter, modifier = modifier.fillMaxWidth()) {
        val unit = (maxWidth / NoteWidth).coerceAtMost(1f)
        Box(
            propagateMinConstraints = true,
            modifier = Modifier
                .widthIn(max = NoteWidth)
                .fillMaxWidth()
                // 부르는 쪽이 높이를 정하면(글 화면) 그 높이를 채운다
                .heightIn(min = minHeight)
                .drawBehind { drawNotebook(image) },
        ) {
            Column(
                content = content,
                modifier = Modifier.padding(
                    start = PageStart * unit,
                    end = PageEnd * unit,
                    top = PageTop * unit,
                    bottom = PageBottom * unit,
                ),
            )
        }
    }
}

/** 위·아래 끝은 그대로 두고, 가운데는 한 칸씩 뒤집어 이어 붙인다. 늘이면 리넨 올이 번진다. */
private fun DrawScope.drawNotebook(image: ImageBitmap) {
    val unit = size.width / image.width
    val end = image.width * END_FRACTION
    val source = end.roundToInt()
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

/** 노트에 쓰는 글: 고운돋움, 줄마다 같은 높이라 공책 줄([ruled])과 맞는다. */
internal val NoteText = TextStyle(
    fontFamily = GowunDodum,
    fontSize = 16.sp,
    lineHeight = 30.sp,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
)

// 그림(388×372dp)에서 잰 종이 안쪽 여백. 왼쪽은 책등으로 말려 들어가는 곳을 비운다.
private val NoteWidth = 388.dp
private val PageStart = 54.dp
private val PageEnd = 38.dp
private val PageTop = 26.dp
private val PageBottom = 52.dp

/** 그대로 두는 위·아래 끝의 높이 = 그림 폭의 17% (66dp). */
private const val END_FRACTION = 0.17f
