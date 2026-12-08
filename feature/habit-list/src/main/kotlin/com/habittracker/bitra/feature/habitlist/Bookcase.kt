package com.habittracker.bitra.feature.habitlist

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.OakWood

/** 책장의 치수. 위 책장 윗면과 아래 선반 줄이 같은 값을 쓴다. */
internal val FrameWidth = 12.dp
internal val PlankFace = 12.dp
internal val PlankFront = 8.dp
internal val PlankHeight = PlankFace + PlankFront
internal val Overhang = 6.dp
private val LegHeight = 34.dp
private val SideShadowWidth = 14.dp
private val PanelTop = Color(0xFFDBC9AB)
private val PanelBottom = Color(0xFFEFE3CF)
private val WoodTint = Color(0x33B8793A)
private val Highlight = Color(0x33FFFFFF)
private val Shade = Color(0x40000000)

/**
 * 나무판 하나(선반 판자). 윗면은 뒤(위)가 조금 어둡고 앞이 밝으며, 앞 모서리는 어둡다.
 * 위에서 비스듬히 본 원근을 이 세 층의 명암만으로 낸다.
 */
@Composable
internal fun Plank(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxWidth().height(PlankHeight)) {
        OakWood(modifier = Modifier.matchParentSize())
        Box(modifier = Modifier.matchParentSize().background(WoodTint))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(PlankFace)
                .background(Brush.verticalGradient(listOf(Shade.copy(alpha = 0.14f), Highlight))),
        )
        Box(modifier = Modifier.offset(y = PlankFace).fillMaxWidth().height(1.dp).background(Highlight))
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(PlankFront)
                .background(Brush.verticalGradient(listOf(Shade.copy(alpha = 0.08f), Shade.copy(alpha = 0.34f)))),
        )
    }
}

/** 세로 기둥(옆판·다리). 안쪽 모서리 쪽이 어두워 둥근 모서리처럼 보인다. */
@Composable
private fun Frame(innerOnRight: Boolean, modifier: Modifier = Modifier) {
    val colors = if (innerOnRight) listOf(Highlight, Shade) else listOf(Shade, Highlight)
    Box(modifier = modifier.width(FrameWidth)) {
        OakWood(modifier = Modifier.matchParentSize())
        Box(modifier = Modifier.matchParentSize().background(WoodTint))
        Box(modifier = Modifier.matchParentSize().background(Brush.horizontalGradient(colors)))
    }
}

/**
 * 선반 한 줄: 뒷판, 양옆 기둥, 아래 판자. [content] 의 병은 판자 윗면 한가운데에 서도록 아래가 겹친다.
 * 줄을 이어 붙이면 칸막이 없이 하나의 책장으로 보인다.
 */
@Composable
internal fun ShelfRow(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Box(modifier = modifier.fillMaxWidth().padding(horizontal = Overhang)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(horizontal = FrameWidth)
                .background(Brush.verticalGradient(listOf(PanelTop, PanelBottom), endY = PANEL_FADE_PX)),
        )
        Plank(modifier = Modifier.align(Alignment.BottomCenter))
        // 줄의 높이는 병 쪽이 정하므로, 기둥과 옆 그림자는 그 높이에 맞춰 깐다 (matchParentSize)
        Row(modifier = Modifier.matchParentSize()) {
            Frame(innerOnRight = false, modifier = Modifier.fillMaxHeight())
            SideShadow(innerOnRight = false)
            Spacer(modifier = Modifier.weight(1f))
            SideShadow(innerOnRight = true)
            Frame(innerOnRight = true, modifier = Modifier.fillMaxHeight())
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = FrameWidth, end = FrameWidth, top = 12.dp, bottom = PlankFace - 2.dp),
            verticalAlignment = Alignment.Bottom,
            content = content,
        )
    }
}

/** 기둥 바로 옆 뒷판에 드리운 옅은 그림자. */
@Composable
private fun SideShadow(innerOnRight: Boolean, modifier: Modifier = Modifier) {
    val soft = Shade.copy(alpha = 0.16f)
    val colors = if (innerOnRight) listOf(Color.Transparent, soft) else listOf(soft, Color.Transparent)
    Box(
        modifier = modifier
            .fillMaxHeight()
            .width(SideShadowWidth)
            .background(Brush.horizontalGradient(colors)),
    )
}

/** 책장 맨 아래: 다리 둘. */
@Composable
internal fun BookcaseLegs(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = Overhang),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Frame(innerOnRight = false, modifier = Modifier.height(LegHeight))
        Frame(innerOnRight = true, modifier = Modifier.height(LegHeight))
    }
}

private const val PANEL_FADE_PX = 260f
