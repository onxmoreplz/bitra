package com.habittracker.bitra.feature.diary

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// 다이어리 화면의 나무 감성: 바탕은 흰색이고, 나무는 얇은 판자 띠·테두리·칩에만 쓴다 (2026-12-12).
internal val OakLight = Color(0xFFE7D3B6)
internal val OakMid = Color(0xFFCBB193)
internal val OakDark = Color(0xFFB69673)
internal val OakBorder = Color(0xFFE9DCC8)
internal val OakChip = Color(0xFFF0DDCC)
internal val WalnutInk = Color(0xFF6E503D)
internal val PaperLine = Color(0xFFF1E9DC)
private val PlankShade = Color(0x33000000)

/** 머리줄 아래에 놓는 얇은 오크 판자 띠. 가는 나뭇결 줄과 아래로 번지는 옅은 그림자를 가진다. */
@Composable
internal fun OakPlankStrip(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(PlankThickness)
                .background(Brush.horizontalGradient(listOf(OakLight, OakMid, OakLight, OakMid)))
                .drawBehind {
                    val step = GRAIN_STEP.toPx()
                    var y = step
                    while (y < size.height) {
                        val grain = Color.White.copy(alpha = GRAIN_ALPHA)
                        drawLine(grain, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                        y += step
                    }
                },
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(PlankShadowHeight)
                .align(Alignment.BottomStart)
                .background(Brush.verticalGradient(listOf(Color.Transparent, PlankShade.copy(alpha = SHADOW_ALPHA)))),
        )
    }
}

private val PlankThickness = 8.dp
private val PlankShadowHeight = 3.dp
private val GRAIN_STEP = 2.dp
private const val GRAIN_ALPHA = 0.28f
private const val SHADOW_ALPHA = 0.10f
