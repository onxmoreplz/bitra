package com.habittracker.bitra.core.designsystem.component

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.R

/** 책장의 치수. 메인 책장과 안내 화면의 선반이 같은 값을 쓴다. */
val FrameWidth = 12.dp
val PlankFace = 12.dp
val PlankFront = 8.dp
val PlankHeight = PlankFace + PlankFront
val Overhang = 6.dp
private val LegHeight = 34.dp
private val SideShadowWidth = 18.dp
private val PanelTop = Color(0xFFEADFCB)
private val PanelBottom = Color(0xFFF4ECDF)
private val ShelfShadowHeight = 22.dp
private val ShadowInset = 4.dp
private val Highlight = Color(0x33FFFFFF)
private val Shade = Color(0x40000000)

/**
 * 나무판 하나(선반 판자). 윗면은 뒤(위)가 조금 어둡고 앞이 밝으며, 앞 모서리는 어둡다.
 * 위에서 비스듬히 본 원근을 이 세 층의 명암만으로 낸다.
 */
@Composable
fun Plank(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxWidth().height(PlankHeight)) {
        // 판자 아래 벽에 드리운 부드러운 그림자. 양끝은 안으로 들여 모서리에서 네모로 잘려 보이지 않게 한다
        Box(
            modifier = Modifier
                .offset(y = PlankHeight)
                .padding(horizontal = ShadowInset)
                .fillMaxWidth()
                .height(ShelfShadowHeight)
                .background(
                    Brush.verticalGradient(
                        listOf(Shade.copy(alpha = 0.28f), Shade.copy(alpha = 0.08f), Color.Transparent),
                    ),
                ),
        )
        Box(modifier = Modifier.fillMaxWidth().height(PlankFace).clip(PlankTopShape)) {
            Image(
                painter = painterResource(R.drawable.oak_shelf_top),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.matchParentSize(),
            )
            // 윗면: 뒤(위)가 어둡고 앞으로 올수록 밝다
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Brush.verticalGradient(listOf(Shade.copy(alpha = 0.10f), Color.Transparent))),
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(PlankFront)
                .clip(PlankFrontShape),
        ) {
            Image(
                painter = painterResource(R.drawable.oak_shelf_front),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
            // 앞면: 아래로 갈수록 어둡다
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Shade.copy(alpha = 0.14f)))),
            )
            // 앞 모서리의 반짝이는 선(윗단)과 아랫단의 어두운 선
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Highlight.copy(alpha = 0.55f)))
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Shade.copy(alpha = 0.18f)),
            )
        }
    }
}

/** 선반 판자 윗면의 오크 나뭇결 그림 (밝고 가는 가로 결). 위에 덮는 명암은 부르는 쪽이 정한다. */
@Composable
fun OakShelfTopImage(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.oak_shelf_top),
        contentDescription = null,
        contentScale = ContentScale.FillBounds,
        modifier = modifier,
    )
}

/** 선반 판자 앞면의 오크 나뭇결 그림 (윗면보다 조금 짙다). */
@Composable
fun OakShelfFrontImage(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.oak_shelf_front),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier,
    )
}

/** 세로 기둥(옆판·다리). 안쪽 모서리 쪽이 어두워 둥근 모서리처럼 보인다. */
@Composable
private fun Frame(innerOnRight: Boolean, modifier: Modifier = Modifier, rounded: Boolean = false) {
    // 바깥 모서리는 빛을 받아 밝고, 안쪽 모서리는 그늘져 어둡다. 가운데는 나무결 그대로 둔다
    val colors = if (innerOnRight) {
        listOf(Highlight, Color.Transparent, Color.Transparent, Shade)
    } else {
        listOf(Shade, Color.Transparent, Color.Transparent, Highlight)
    }
    Box(modifier = modifier.width(FrameWidth).clip(if (rounded) LegShape else RectangleShape)) {
        Image(
            painter = painterResource(R.drawable.oak_shelf_post),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize(),
        )
        Box(modifier = Modifier.matchParentSize().background(Brush.horizontalGradient(colors)))
    }
}

/**
 * 선반 한 줄: 뒷판, 양옆 기둥, 아래 판자. [content] 의 병은 판자 윗면 한가운데에 서도록 아래가 겹친다.
 * 줄을 이어 붙이면 칸막이 없이 하나의 책장으로 보인다.
 */
@Composable
fun ShelfRow(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Box(modifier = modifier.fillMaxWidth().padding(horizontal = Overhang)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(horizontal = FrameWidth)
                .background(Brush.verticalGradient(listOf(PanelTop, PanelBottom), endY = PANEL_FADE_PX)),
        )
        // 위 판자가 뒷판에 드리운 그림자
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(horizontal = FrameWidth)
                .background(
                    Brush.verticalGradient(
                        listOf(Shade.copy(alpha = 0.20f), Color.Transparent),
                        endY = TOP_SHADOW_PX,
                    ),
                ),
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
    val soft = Shade.copy(alpha = 0.22f)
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
fun BookcaseLegs(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = Overhang),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Frame(innerOnRight = false, modifier = Modifier.height(LegHeight), rounded = true)
        Frame(innerOnRight = true, modifier = Modifier.height(LegHeight), rounded = true)
    }
}

/** 판자 바깥 모서리의 둥글기 (2026-12-10). 윗면은 위쪽 모서리, 앞면은 아래쪽 모서리를 둥글게 해 한 덩어리 판자로 보이게 한다. */
private val PlankRadius = 2.dp
private val PlankTopShape = RoundedCornerShape(topStart = PlankRadius, topEnd = PlankRadius)
private val PlankFrontShape = RoundedCornerShape(bottomStart = PlankRadius, bottomEnd = PlankRadius)
private val LegShape = RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp)

private const val PANEL_FADE_PX = 260f
private const val TOP_SHADOW_PX = 90f

/** 선반 판자 앞면의 오크 나뭇결 그림. 위에 덮는 색은 부르는 쪽이 정한다. */
@Composable
fun OakShelfFrontImage(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.oak_shelf_front),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier,
    )
}
