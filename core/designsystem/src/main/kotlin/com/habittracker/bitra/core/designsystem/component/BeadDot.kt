package com.habittracker.bitra.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.model.BeadColor

/**
 * 구슬 색 점. 함께 채우는 병에서 이름 옆에 붙여, 색만이 아니라 이름으로도 누구 구슬인지 알게 한다.
 * 상세 화면(몫·한 해 보기)과 참여 화면이 같이 쓴다.
 */
@Composable
fun BeadDot(color: BeadColor, modifier: Modifier = Modifier, size: Dp = 10.dp) {
    val (light, shade) = when (color) {
        BeadColor.WOOD -> JarArt.WoodBead to JarArt.WoodBeadShade
        BeadColor.WHITE -> JarArt.WhiteBead to JarArt.WhiteBeadShade
    }
    Box(
        modifier = modifier
            .size(size)
            .background(Brush.radialGradient(listOf(light, shade)), CircleShape)
            .border(1.dp, shade, CircleShape),
    )
}
