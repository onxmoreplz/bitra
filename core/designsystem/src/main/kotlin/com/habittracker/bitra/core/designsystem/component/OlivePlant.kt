package com.habittracker.bitra.core.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.habittracker.bitra.core.designsystem.R
import kotlin.math.roundToInt

/**
 * 메인 책장과 안내 2장이 함께 쓰는 올리브나무 화분 그림 (2026-12-10).
 * 그림(`olive_plant.webp`)은 시안 이미지에서 나무와 화분만 오려 낸 것이다. 화분 밑동은 위 테두리와 같은 원근의 호로 다듬었다
 * (얕은 호는 평평하게 잘라 낸 것처럼 보였다). 스토어 출시 전에 이미지 사용 권한을 확인한다.
 */
@Composable
fun rememberOlivePlant(): ImageBitmap = ImageBitmap.imageResource(R.drawable.olive_plant)

/** 화분 폭(dp). 그림의 비율은 [plant] 가 정한다. */
const val OLIVE_WIDTH_DP = 96f

/** 판자 윗면(높이 [PlankFace])에서 화분 바닥이 놓이는 깊이. 0이면 앞 모서리, 1이면 뒤 모서리. */
const val OLIVE_POT_DEPTH = 0.3f

/** 그림에서 화분 몸통 가운데는 그림 가운데보다 왼쪽(폭의 5%)에 있다. */
private const val POT_OFF_CENTER = 0.05f
// 화분 바닥 호(그림에서 폭 203px, 깊이 32px)와 같은 모양을 앞쪽으로 1dp 정도만 더 내민 타원이다.
// 호 아래로 따로 떨어진 접시처럼 보이면 화분이 떠 보여서, 타원 가운데를 바닥 호의 가운데에 맞춘다 (2026-12-10)
private const val CONTACT_WIDTH = 0.49f
private const val CONTACT_HEIGHT = 14f
private const val CONTACT_LIFT = 0.92f
private const val SHADOW_SHIFT = 34f
private val PlantShadow = Color(0x226E503D)
private val ContactShadow = Color(0x33000000)

/** 나무 키를 이만큼(dp) 줄인다 (2026-12-13). 메인·안내 화면이 같은 그림 함수를 쓰므로 한꺼번에 적용된다. */
private const val OLIVE_TRIM_DP = 8f

/** 그림 전체를 같은 비율로 줄여 높이가 [OLIVE_TRIM_DP] 만큼 낮아지게 하는 배율. */
private fun oliveTrim(plant: ImageBitmap, unit: Float): Float {
    val height = OLIVE_WIDTH_DP * unit * plant.height / plant.width
    return (height - OLIVE_TRIM_DP * unit) / height
}

/** 화분 바닥이 판자에 놓인 느낌을 주는 작은 접촉 그림자. [base] 는 화분 바닥 가운데. */
fun DrawScope.drawOliveContactShadow(plant: ImageBitmap, base: Offset, plantGrowth: Float) {
    val unit = density
    val growth = plantGrowth * oliveTrim(plant, unit)
    val size = Size(OLIVE_WIDTH_DP * unit * CONTACT_WIDTH * growth, CONTACT_HEIGHT * unit * growth)
    val potX = base.x - OLIVE_WIDTH_DP * unit * growth * POT_OFF_CENTER
    drawOval(ContactShadow, Offset(potX - size.width / 2f, base.y - size.height * CONTACT_LIFT), size)
}

/** [base] 는 화분 바닥 가운데. 그림 바닥을 [base] 에 맞춰 [growth] 배로 키워 그린다. [shadow] 면 벽에 비친 옅은 그림자다. */
fun DrawScope.drawOlivePlant(plant: ImageBitmap, base: Offset, plantGrowth: Float, shadow: Boolean) {
    val unit = density
    val growth = plantGrowth * oliveTrim(plant, unit)
    val width = OLIVE_WIDTH_DP * unit
    val height = width * plant.height / plant.width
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
