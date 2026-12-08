package com.habittracker.bitra.feature.habitlist

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope

/** 빛줄기 하나: 윗변의 시작 위치와 너비(화면 너비 비율). */
private data class Beam(val start: Float, val width: Float)

private val Beams = listOf(Beam(-0.12f, 0.12f), Beam(0.1f, 0.07f), Beam(0.3f, 0.14f), Beam(0.58f, 0.06f))
private val BeamStart = Color(0x38FFE3A3)
private val BeamEnd = Color(0x00FFE3A3)

/** 창이 왼쪽 위에 있는 듯, 위에서 오른쪽 아래로 비스듬히 비치는 옅은 빛줄기. 눌러도 반응하지 않는다. */
@Composable
internal fun SunBeams(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) { drawBeams() }
}

private fun DrawScope.drawBeams() {
    val length = size.height * BEAM_LENGTH
    val shift = length * BEAM_SLANT
    val fade = Brush.verticalGradient(listOf(BeamStart, BeamEnd), startY = 0f, endY = length)
    Beams.forEach { beam ->
        val left = size.width * beam.start
        val right = left + size.width * beam.width
        val path = Path().apply {
            moveTo(left, 0f)
            lineTo(right, 0f)
            lineTo(right + shift, length)
            lineTo(left + shift, length)
            close()
        }
        drawPath(path, fade)
    }
}

private const val BEAM_LENGTH = 0.55f
private const val BEAM_SLANT = 0.5f
