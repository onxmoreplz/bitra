package com.habittracker.bitra.feature.habitlist

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.OliveStages
import com.habittracker.bitra.core.designsystem.component.OLIVE_SAUCER_LIFT
import com.habittracker.bitra.core.designsystem.component.drawOliveSaucer
import com.habittracker.bitra.core.designsystem.component.drawOliveStage
import com.habittracker.bitra.core.designsystem.component.drawOliveStageContactShadow
import com.habittracker.bitra.core.designsystem.component.rememberOliveStage

private val FloorLine = Color(0xFFE7E5E2)
private val FloorTop = 8.dp
private val FloorBottom = 20.dp
private val FloorMargin = 8.dp
private val FloorLineWidth = 2.dp
private const val FLOOR_X = 0.33f

/**
 * 선반 위에 못 올라갈 만큼 자란 올리브나무가 서는 바닥 (2026-12-14). 마지막 병 선반 아래, 목록 끝에 놓여
 * 목록과 함께 스크롤한다. 바닥은 옅은 선과 화분 아래 그림자로만 나타낸다.
 */
@Composable
internal fun OliveFloor(stage: Int, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val plant = rememberOliveStage(stage)
    val description = oliveDescription(stage)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(OliveStages.heightDp(stage).dp + FloorTop + FloorBottom)
            .oliveTappable(
                key = stage,
                description = description,
                bounds = { size ->
                    val tree = OliveStages.heightDp(stage).dp.toPx()
                    val half = tree * plant.width / plant.height / 2f
                    val margin = OliveTapMargin.toPx()
                    val centerX = maxOf(size.width * FLOOR_X, half + FloorMargin.toPx())
                    val baseY = size.height - FloorBottom.toPx()
                    Rect(centerX - half - margin, baseY - tree - margin, centerX + half + margin, baseY + margin)
                },
                onOpen = onOpen,
            ),
    ) {
        val halfWidth = OliveStages.heightDp(stage).dp.toPx() * plant.width / plant.height / 2f
        val centerX = maxOf(size.width * FLOOR_X, halfWidth + FloorMargin.toPx())
        val base = Offset(centerX, size.height - FloorBottom.toPx())
        drawLine(
            brush = Brush.horizontalGradient(listOf(Color.Transparent, FloorLine, FloorLine, Color.Transparent)),
            start = Offset(0f, base.y),
            end = Offset(size.width, base.y),
            strokeWidth = FloorLineWidth.toPx(),
        )
        // 선반 위 화분과 같은 토분 받침 (2026-12-16 시안)
        val pot = base - Offset(0f, OLIVE_SAUCER_LIFT.dp.toPx())
        drawOliveSaucer(plant, base, stage, front = false)
        drawOliveStageContactShadow(pot, stage)
        drawOliveStage(plant, pot, stage, shadow = false)
        drawOliveSaucer(plant, base, stage, front = true)
    }
}
