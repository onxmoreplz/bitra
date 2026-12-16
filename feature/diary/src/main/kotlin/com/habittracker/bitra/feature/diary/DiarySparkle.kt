package com.habittracker.bitra.feature.diary

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.dp

/** 버튼 오른쪽의 작은 네 꼭지 별 (2026-12-15 시안): 글자를 가리지 않게 옅게 깐다. */
@Composable
internal fun Sparkle(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(SparkleSize)) {
        val c = size.width / 2f
        val waist = c * SPARKLE_WAIST
        val star = Path().apply {
            moveTo(c, 0f)
            quadraticTo(c + waist, c - waist, size.width, c)
            quadraticTo(c + waist, c + waist, c, size.height)
            quadraticTo(c - waist, c + waist, 0f, c)
            quadraticTo(c - waist, c - waist, c, 0f)
            close()
        }
        drawPath(star, SparkleInk)
    }
}

private val SparkleSize = 26.dp
private const val SPARKLE_WAIST = 0.18f
private val SparkleInk = Color(0x66FFFFFF)
