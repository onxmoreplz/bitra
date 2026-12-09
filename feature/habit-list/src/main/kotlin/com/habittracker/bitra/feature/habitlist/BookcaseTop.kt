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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import com.habittracker.bitra.core.designsystem.component.Plank
import com.habittracker.bitra.core.designsystem.component.PlankFace
import com.habittracker.bitra.core.designsystem.component.PlankFront

private val TopHeight = 188.dp
private val SaucerColors = listOf(Color(0xFFD08A62), Color(0xFFB96F49), Color(0xFF9C5A39))

/**
 * 책장 윗면(책이 들어가지 않는 곳)과 그 위의 작은 올리브나무 화분.
 * 화분은 윗면 판자의 윗면 위에 서서, 판자 위에 접촉 그림자를 드리운다.
 *
 * 나무 그림(`olive_plant.webp`)은 개발자가 준 시안 이미지에서 나무와 화분만 오려 낸 것이다 (2026-12-08).
 * 받침은 시안에 워터마크가 겹쳐 있어 따로 그린다. 스토어 출시 전에 이미지 사용 권한을 확인한다.
 */
@Composable
internal fun BookcaseTop(growth: Float, modifier: Modifier = Modifier) {
    val plant = ImageBitmap.imageResource(R.drawable.olive_plant)
    Box(modifier = modifier.fillMaxWidth().height(TopHeight)) {
        Canvas(modifier = Modifier.fillMaxWidth().height(TopHeight)) {
            val unit = density
            val base = Offset(size.width * POT_X, size.height - (PlankFront.toPx() + PlankFace.toPx() * POT_DEPTH))
            drawPlant(plant, base, unit, growth)
        }
        Plank(modifier = Modifier.align(Alignment.BottomCenter))
    }
}

/** [base] 는 받침 가운데 아래. 나무 그림은 받침 위에서 [growth] 배로 자라 올라간다. */
private fun DrawScope.drawPlant(plant: ImageBitmap, base: Offset, unit: Float, growth: Float) {
    val width = PLANT_WIDTH * unit
    val height = width * plant.height / plant.width
    val saucerWidth = width * SAUCER_SHARE
    val saucerHeight = SAUCER_HEIGHT * unit
    val saucerTop = base.y - saucerHeight
    // 판자에 드리운 접촉 그림자
    drawOval(
        color = ContactShadow,
        topLeft = Offset(base.x - saucerWidth * SHADOW_SHARE, base.y - saucerHeight * SHADOW_RAISE),
        size = Size(saucerWidth * SHADOW_SHARE * 2, saucerHeight * SHADOW_HEIGHT),
    )
    withTransform({ scale(growth, growth, pivot = Offset(base.x, saucerTop)) }) {
        val plantTop = saucerTop - height + saucerHeight * POT_SINK
        drawImage(
            image = plant,
            dstOffset = IntOffset((base.x - width / 2f).roundToInt(), plantTop.roundToInt()),
            dstSize = IntSize(width.roundToInt(), height.roundToInt()),
            filterQuality = FilterQuality.High,
        )
        // 화분 밑동의 잘린 자리를 받침이 덮는다
        drawOval(
            brush = Brush.horizontalGradient(
                SaucerColors,
                startX = base.x - saucerWidth / 2f,
                endX = base.x + saucerWidth / 2f,
            ),
            topLeft = Offset(base.x - saucerWidth / 2f, saucerTop),
            size = Size(saucerWidth, saucerHeight),
        )
    }
}

private val ContactShadow = Color(0x40000000)
private const val POT_X = 0.27f
private const val POT_DEPTH = 0.55f
private const val PLANT_WIDTH = 96f
private const val SAUCER_SHARE = 0.62f
private const val SAUCER_HEIGHT = 9f
private const val SHADOW_SHARE = 0.55f
private const val SHADOW_RAISE = 0.35f
private const val SHADOW_HEIGHT = 1f
private const val POT_SINK = 0.55f
