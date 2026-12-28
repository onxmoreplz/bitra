package com.habittracker.bitra.feature.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.layout.height
import androidx.glance.layout.width
import kotlin.math.ceil
import com.habittracker.bitra.core.designsystem.R as DesignR

internal fun titleStyle(color: Color) = LabelStyle(DesignR.font.maruburi_semibold, TITLE_DP, color)

/** 담은 수. 앱의 병 글줄과 같은 세리프 숫자다. */
internal fun countStyle(color: Color) = LabelStyle(DesignR.font.maruburi_semibold, SMALL_DP, color)

internal fun smallStyle(color: Color) = LabelStyle(DesignR.font.pretendard_regular, SMALL_DP, color)

/** 위젯 글자 모양. 앱 화면과 같은 글꼴을 쓴다. */
internal data class LabelStyle(
    val font: Int,
    val sizeDp: Float,
    val color: Color,
)

/**
 * 위젯의 글 한 덩어리. 위젯 글자(RemoteViews)에는 앱에 넣은 글꼴을 지정할 수 없어 그림으로 그린다 (2026-12-15).
 * [maxWidth] 를 넘으면 줄을 바꾸고, [maxLines] 를 넘으면 "…" 로 줄인다. 글자 크기는 앱 화면처럼 dp 라 기기 글꼴 크기 설정을 따르지 않는다 (2026-12-23).
 * 화면 읽기에는 글 그대로를 알려 준다.
 */
@Composable
internal fun WidgetLabel(
    text: CharSequence,
    style: LabelStyle,
    maxWidth: Dp,
    modifier: GlanceModifier = GlanceModifier,
    maxLines: Int = 1,
    centered: Boolean = false,
) {
    val context = LocalContext.current
    val density = context.resources.displayMetrics.density
    val frame = LabelFrame((maxWidth.value * density).toInt(), maxLines, centered)
    val bitmap = labelBitmap(context, text, style, frame)
    Image(
        provider = ImageProvider(bitmap),
        contentDescription = text.toString(),
        modifier = modifier.width((bitmap.width / density).dp).height((bitmap.height / density).dp),
    )
}

/** 글을 그릴 칸: 최대 너비(px)와 줄 수, 가운데 맞춤 여부. */
private class LabelFrame(val maxWidthPx: Int, val maxLines: Int, val centered: Boolean)

private fun labelBitmap(
    context: Context,
    text: CharSequence,
    style: LabelStyle,
    frame: LabelFrame,
): Bitmap {
    val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = context.resources.getFont(style.font)
        textSize = style.sizeDp * context.resources.displayMetrics.density
        color = style.color.toArgb()
    }
    val limit = frame.maxWidthPx.coerceAtLeast(1)
    val width = ceil(Layout.getDesiredWidth(text, paint)).toInt().coerceIn(1, limit)
    val alignment = if (frame.centered) Layout.Alignment.ALIGN_CENTER else Layout.Alignment.ALIGN_NORMAL
    val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
        .setAlignment(alignment)
        .setMaxLines(frame.maxLines)
        .setEllipsize(TextUtils.TruncateAt.END)
        .setIncludePad(false)
        .build()
    val bitmap = Bitmap.createBitmap(width, layout.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
    layout.draw(Canvas(bitmap))
    return bitmap
}

private const val TITLE_DP = 14f
private const val SMALL_DP = 12f
