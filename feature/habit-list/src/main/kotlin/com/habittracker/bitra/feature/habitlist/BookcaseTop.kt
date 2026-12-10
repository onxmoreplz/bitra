package com.habittracker.bitra.feature.habitlist

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.OLIVE_POT_DEPTH
import com.habittracker.bitra.core.designsystem.component.PlankFace
import com.habittracker.bitra.core.designsystem.component.PlankFront
import com.habittracker.bitra.core.designsystem.component.PlankHeight
import com.habittracker.bitra.core.designsystem.component.WallShelf
import com.habittracker.bitra.core.designsystem.component.drawOliveContactShadow
import com.habittracker.bitra.core.designsystem.component.drawOlivePlant
import com.habittracker.bitra.core.designsystem.component.rememberOlivePlant

private val TopHeight = 222.dp

/**
 * 책장 윗면(책이 들어가지 않는 곳)과 그 위의 작은 올리브나무 화분.
 * 화분은 판자 윗면 위에 서고, 그림과 그리는 방법은 안내 2장과 함께 쓴다 (`OlivePlant.kt`).
 */
@Composable
internal fun BookcaseTop(growth: Float, modifier: Modifier = Modifier) {
    val plant = rememberOlivePlant()
    Box(modifier = modifier.fillMaxWidth().height(TopHeight)) {
        WallShelf(modifier = Modifier.align(Alignment.BottomCenter)) {}
        // 화분은 판자 뒤에 그리지 않고 위에 그려, 밑동이 판자에 가려지지 않게 한다 (2026-12-09)
        Canvas(modifier = Modifier.fillMaxWidth().height(TopHeight)) {
            val potDepth = PlankFront.toPx() + PlankFace.toPx() * OLIVE_POT_DEPTH
            val base = Offset(size.width * POT_X, size.height - potDepth)
            // 벽에 비친 그림자는 판자 뒤쪽 모서리 위까지만 그린다 (판자 윗면에 네모로 걸치지 않게)
            clipRect(bottom = size.height - PlankHeight.toPx()) { drawOlivePlant(plant, base, growth, shadow = true) }
            drawOliveContactShadow(base, growth)
            drawOlivePlant(plant, base, growth, shadow = false)
        }
    }
}

private const val POT_X = 0.25f
