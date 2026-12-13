package com.habittracker.bitra.feature.onboarding

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.OLIVE_POT_DEPTH
import com.habittracker.bitra.core.designsystem.component.PlankFace
import com.habittracker.bitra.core.designsystem.component.drawOliveContactShadow
import com.habittracker.bitra.core.designsystem.component.drawOlivePlant
import com.habittracker.bitra.core.designsystem.component.rememberOlivePlant

private const val PLANT_SCALE = 0.85f

/** 칸 바닥은 판자 윗면 앞쪽 가까이 있어, 화분 바닥(윗면 가운데쯤)과의 차이를 이만큼 보정한다. */
private val PlantSink = 2.dp

/** 선반 오른쪽 끝의 올리브 화분. 바닥이 판자 윗면 위에 오도록 칸 바닥에서 살짝 띄운다. */
@Composable
internal fun ShelfPlant(modifier: Modifier = Modifier) {
    val plant = rememberOlivePlant()
    Canvas(modifier = modifier) {
        val lift = PlankFace.toPx() * OLIVE_POT_DEPTH - PlantSink.toPx()
        drawOliveContactShadow(plant, Offset(size.width / 2f, size.height - lift), PLANT_SCALE)
        drawOlivePlant(plant, Offset(size.width / 2f, size.height - lift), PLANT_SCALE, shadow = false)
    }
}
