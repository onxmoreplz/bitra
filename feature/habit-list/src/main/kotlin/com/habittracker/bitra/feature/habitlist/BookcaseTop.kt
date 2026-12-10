package com.habittracker.bitra.feature.habitlist

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import com.habittracker.bitra.core.designsystem.component.WallShelf
import com.habittracker.bitra.core.designsystem.component.PlankFace
import com.habittracker.bitra.core.designsystem.component.PlankFront
import com.habittracker.bitra.core.designsystem.component.PlankHeight

private val TopHeight = 188.dp

/**
 * 책장 윗면(책이 들어가지 않는 곳)과 그 위의 작은 올리브나무 화분.
 * 화분은 윗면 판자의 윗면 가장자리에 선다 (받침·그림자는 2026-12-09 뺌: 판자 위에 갈색 찌꺼기로 보임).
 *
 * 나무 그림(`olive_plant.webp`)은 개발자가 준 시안 이미지에서 나무와 화분만 오려 낸 것이다 (2026-12-08).
 * 2026-12-10 에 화분 밑동을 둥근 호(타원)로 다듬었다: 원본은 받침이 반쯤 잘린 채
 * 납작하게 끝나 판자에 놓으면 잘려 보였다.
 * 스토어 출시 전에 이미지 사용 권한을 확인한다.
 */
@Composable
internal fun BookcaseTop(growth: Float, modifier: Modifier = Modifier) {
    val plant = ImageBitmap.imageResource(R.drawable.olive_plant)
    Box(modifier = modifier.fillMaxWidth().height(TopHeight)) {
        WallShelf(modifier = Modifier.align(Alignment.BottomCenter)) {}
        // 화분은 판자 뒤에 그리지 않고 위에 그려, 밑동이 판자에 가려지지 않게 한다 (2026-12-09)
        Canvas(modifier = Modifier.fillMaxWidth().height(TopHeight)) {
            val unit = density
            val base = Offset(size.width * POT_X, size.height - (PlankFront.toPx() + PlankFace.toPx() * POT_DEPTH))
            // 벽에 비친 그림자는 판자 뒤쪽 모서리 위까지만 그린다 (판자 윗면에 네모로 걸치지 않게)
            clipRect(bottom = size.height - PlankHeight.toPx()) { drawPlant(plant, base, unit, growth, shadow = true) }
            // 화분 바닥이 판자에 놓인 느낌: 밑동에 작은 접촉 그림자 (바닥이 잘려 보이지 않게, 2026-12-10)
            val contact = Size(PLANT_WIDTH * unit * CONTACT_WIDTH * growth, CONTACT_HEIGHT * unit)
            val potX = base.x - PLANT_WIDTH * unit * growth * POT_OFF_CENTER
            drawOval(ContactShadow, Offset(potX - contact.width / 2f, base.y - contact.height / 2f), contact)
            drawPlant(plant, base, unit, growth, shadow = false)
        }
    }
}

/** [base] 는 화분 바닥 가운데. 나무 그림은 바닥을 판자 윗면 가장자리에 맞춰 [growth] 배로 자라 올라간다. */
private fun DrawScope.drawPlant(plant: ImageBitmap, base: Offset, unit: Float, growth: Float, shadow: Boolean) {
    val width = PLANT_WIDTH * unit
    val height = width * plant.height / plant.width
    // 벽에 비치는 그림자: 같은 그림을 오른쪽으로 옮겨 옅은 갈색 한 가지 색으로 칠한다
    val shift = if (shadow) SHADOW_SHIFT * unit else 0f
    withTransform({ scale(growth, growth, pivot = base) }) {
        drawImage(
            image = plant,
            dstOffset = IntOffset((base.x - width / 2f + shift).roundToInt(), (base.y - height).roundToInt()),
            dstSize = IntSize(width.roundToInt(), height.roundToInt()),
            filterQuality = FilterQuality.High,
            colorFilter = if (shadow) ColorFilter.tint(PlantShadow, BlendMode.SrcIn) else null,
        )
    }
}

private const val POT_X = 0.25f
private const val SHADOW_SHIFT = 34f
private val PlantShadow = Color(0x226E503D)
private const val POT_DEPTH = 0.45f
private const val CONTACT_WIDTH = 0.42f
/** 그림에서 화분 몸통 가운데는 그림 가운데보다 왼쪽(폭의 5%)에 있다. */
private const val POT_OFF_CENTER = 0.05f
private const val CONTACT_HEIGHT = 5f
private val ContactShadow = Color(0x40000000)
private const val PLANT_WIDTH = 96f
