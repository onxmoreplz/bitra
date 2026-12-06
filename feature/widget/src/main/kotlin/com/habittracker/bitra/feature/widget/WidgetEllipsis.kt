package com.habittracker.bitra.feature.widget

import android.graphics.Paint
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import android.util.TypedValue
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.glance.LocalContext

/**
 * 한 줄에 들어가지 않는 이름을 "…" 로 줄인다. 위젯 글자(RemoteViews)는 끝을 말줄임하지 않고 잘라 버릴 수 있어서
 * 칸 너비([width])에 맞춰 미리 줄여 둔다. 굵은 글꼴로 재서, 실제 글꼴보다 조금 일찍 줄일지언정 넘치지 않게 한다.
 */
@Composable
internal fun ellipsized(text: String, width: Dp, sizeSp: Float): String {
    val metrics = LocalContext.current.resources.displayMetrics
    val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sizeSp, metrics)
        typeface = Typeface.DEFAULT_BOLD
    }
    val available = (width.value * metrics.density).coerceAtLeast(0f)
    return TextUtils.ellipsize(text, paint, available, TextUtils.TruncateAt.END).toString()
}
