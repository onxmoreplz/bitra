package com.habittracker.bitra.feature.habitdetail

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.NumberFormat

/** 판 위쪽의 범례 한 줄 (2026-12-18 시안): ● 수행한 날 · ○ 놓친 날 · 19 도래하지 않은 날. 화면 읽기에서는 건너뛴다. */
@Composable
internal fun MonthLegend(modifier: Modifier = Modifier) {
    val sample = remember { NumberFormat.getInstance().format(SAMPLE_DAY) }
    Row(
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth().clearAndSetSemantics {},
    ) {
        LegendDot(filled = true, label = stringResource(R.string.habit_detail_legend_done))
        LegendSeparator()
        LegendDot(filled = false, label = stringResource(R.string.habit_detail_legend_missed))
        LegendSeparator()
        Text(text = sample, style = LegendStyle, color = LegendFaded)
        Spacer(Modifier.width(LEGEND_TEXT_GAP))
        LegendText(stringResource(R.string.habit_detail_legend_upcoming))
    }
}

@Composable
private fun LegendDot(filled: Boolean, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(DOT_SIZE)) {
            val stroke = 1.dp.toPx()
            if (filled) {
                drawCircle(DotWalnut)
            } else {
                drawCircle(DotMaple)
                drawCircle(DotMapleEdge, radius = size.minDimension / 2 - stroke / 2, style = Stroke(stroke))
            }
        }
        Spacer(Modifier.width(LEGEND_TEXT_GAP))
        LegendText(label)
    }
}

@Composable
private fun LegendText(text: String) {
    Text(text = text, style = LegendStyle, color = LegendInk)
}

@Composable
private fun LegendSeparator() {
    Text(
        text = SEPARATOR,
        style = LegendStyle,
        color = LegendFaded,
        textAlign = TextAlign.Center,
        modifier = Modifier.width(SEPARATOR_WIDTH),
    )
}

private const val SAMPLE_DAY = 19
private const val SEPARATOR = "·"
private val DOT_SIZE = 12.dp
private val LEGEND_TEXT_GAP = 5.dp
private val SEPARATOR_WIDTH = 16.dp
private val LegendInk = Color(0xFF5A4636)
private val LegendFaded = Color(0xFFAE9F86)
private val DotWalnut = Color(0xFF7A4A30)
private val DotMaple = Color(0xFFF6EAD3)
private val DotMapleEdge = Color(0xFFB99E74)
private val LegendStyle
    @Composable get() = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp)
