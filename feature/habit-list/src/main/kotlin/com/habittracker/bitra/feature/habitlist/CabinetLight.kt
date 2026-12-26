package com.habittracker.bitra.feature.habitlist

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.unit.Dp
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.drawLit

/**
 * 보관함이 받는 빛 (2026-12-26). 나무는 방과 같이 어두워지지만 유리 안의 불빛은 밤에도 그대로 켜져 있고,
 * 그 빛이 벽과 마루로 옅게 번진다 ([lampSpill]).
 */
internal fun Modifier.cabinetLight(light: RoomLight): Modifier = drawWithContent {
    val glow = light.darkness
    drawLit(light.filter())
    if (glow == 0f) return@drawWithContent
    Windows.forEach { window ->
        clipRect(
            left = size.width * window.left,
            top = size.height * window.top,
            right = size.width * window.right,
            bottom = size.height * window.bottom,
        ) {
            drawIntoCanvas { canvas ->
                canvas.saveLayer(Rect(0f, 0f, size.width, size.height), Paint().apply { alpha = LAMP_ALPHA * glow })
                this@drawWithContent.drawContent()
                canvas.restore()
            }
        }
    }
}

/** 보관함 묶음(알약과 장) 뒤에 까는 불빛. 장은 묶음의 맨 아래에 있고 높이가 [cabinetHeight] 다. 알약보다 뒤라 글자를 덮지 않는다. */
internal fun Modifier.lampSpill(light: RoomLight, cabinetHeight: Dp): Modifier = drawBehind {
    val strength = light.darkness
    if (strength == 0f) return@drawBehind
    val center = Offset(size.width / 2f, size.height - cabinetHeight.toPx() * SPILL_CENTER)
    val radius = size.width * SPILL_RADIUS
    drawCircle(
        brush = Brush.radialGradient(
            SPILL_INNER to LampLight.copy(alpha = SPILL_ALPHA * strength),
            1f to Color.Transparent,
            center = center,
            radius = radius,
        ),
        radius = radius,
        center = center,
    )
}

/** 장 그림에서 유리가 차지하는 두 칸 (그림 크기에 대한 비율). */
private val Windows = listOf(
    Rect(left = 0.119f, top = 0.174f, right = 0.478f, bottom = 0.648f),
    Rect(left = 0.522f, top = 0.180f, right = 0.883f, bottom = 0.654f),
)
private val LampLight = Color(0xFFFFD9B0)
private const val LAMP_ALPHA = 0.94f
private const val SPILL_ALPHA = 0.22f
private const val SPILL_CENTER = 0.55f
private const val SPILL_RADIUS = 0.78f
private const val SPILL_INNER = 0.45f
