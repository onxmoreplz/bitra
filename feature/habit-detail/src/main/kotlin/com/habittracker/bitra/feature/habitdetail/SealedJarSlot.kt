package com.habittracker.bitra.feature.habitdetail

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.jarscene.BeadColors
import com.habittracker.bitra.core.jarscene.JarSceneLayout
import com.habittracker.bitra.core.jarscene.JarStill
import com.habittracker.bitra.core.jarscene.SettledPile
import com.habittracker.bitra.core.model.BeadStyle

/** 병 그림 상자(가로 220 : 세로 300)의 비율. */
private const val STILL_ASPECT = 300f / 220f

/** 병 상자 폭 ÷ 눈에 보이는 병 높이. */
private const val WIDTH_PER_HEIGHT = 1f / (STILL_ASPECT * JarSceneLayout.VISIBLE_JAR_FRACTION)

/** 병 바닥선이 [SealedJarSlot] 아래 끝에서 떨어진 높이. */
internal val JarFoot = 4.dp

private val ShadeInk = Color(0xFF1E1108)
private const val FOOT_SINK = 0.3f
private const val SHADOW_CORE = 0.55f
private const val SHADOW_CORE_ALPHA = 0.75f

/** 가는 선 위에 선 병의 그림자: 바닥이 보이지 않아 옆으로만 번진다. */
internal val LineShadows = listOf(
    FootShadow(width = 0.62f, height = 0.13f, shift = 0.04f, alpha = 0.5f),
    FootShadow(width = 1.1f, height = 0.17f, shift = 0.28f, alpha = 0.36f),
)

/**
 * 봉인한 병 하나가 서는 칸 (완성 병의 메모 시트). [jarHeight] 는 눈에 보이는 병 높이다.
 * 병 그림 상자는 칸보다 크므로 칸 위에 걸쳐 두고, 병이 칸 맨 위에서 시작하게 올린다.
 */
@Composable
internal fun SealedJarSlot(
    capacity: Int,
    beadStyle: BeadStyle,
    pile: SettledPile?,
    jarHeight: Dp,
    modifier: Modifier = Modifier,
    beadColors: BeadColors? = null,
) {
    val box = jarHeight * WIDTH_PER_HEIGHT
    val boxHeight = box * STILL_ASPECT
    val slotHeight = boxHeight * JarSceneLayout.JAR_HEIGHT_FRACTION + JarFoot
    Box(modifier = modifier.width(box).height(slotHeight)) {
        pile?.let {
            JarStill(
                beadCount = capacity,
                beadStyle = beadStyle,
                capacity = capacity,
                sealed = true,
                pile = it,
                beadColors = beadColors,
                modifier = Modifier
                    .wrapContentSize(Alignment.TopCenter, unbounded = true)
                    .width(box)
                    .offset(y = -boxHeight * (JarSceneLayout.FLOOR_FRACTION - JarSceneLayout.JAR_HEIGHT_FRACTION)),
            )
        }
    }
}

/** 병이 바닥에 드리우는 그림자: 밑동에 붙은 짙은 것과, 빛 반대쪽(오른쪽)으로 번지는 옅은 것. */
internal fun Modifier.jarFootShadow(
    jarHeight: Dp,
    shadows: List<FootShadow>,
    shown: () -> Float,
): Modifier = drawBehind {
    val floor = size.height - JarFoot.toPx()
    val jar = jarHeight.toPx()
    shadows.forEach { cast ->
        val alpha = cast.alpha * shown()
        val width = jar * cast.width
        val height = jar * cast.height
        val center = Offset(size.width / 2f + jar * cast.shift, floor - height * FOOT_SINK)
        // 둥근 번짐을 납작하게 눌러 바닥에 눕힌다
        withTransform({ scale(scaleX = 1f, scaleY = height / width, pivot = center) }) {
            drawCircle(
                brush = Brush.radialGradient(
                    0f to ShadeInk.copy(alpha = alpha),
                    SHADOW_CORE to ShadeInk.copy(alpha = alpha * SHADOW_CORE_ALPHA),
                    1f to ShadeInk.copy(alpha = 0f),
                    center = center,
                    radius = width / 2f,
                ),
                radius = width / 2f,
                center = center,
            )
        }
    }
}

/** 병 높이의 배수로 적은 바닥 그림자 하나. */
@Immutable
internal class FootShadow(
    val width: Float,
    val height: Float,
    val shift: Float,
    val alpha: Float,
)
