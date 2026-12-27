package com.habittracker.bitra.feature.habitdetail

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.litBy
import com.habittracker.bitra.core.jarscene.JarSceneLayout
import com.habittracker.bitra.core.jarscene.JarStill
import com.habittracker.bitra.core.jarscene.SettledPile
import com.habittracker.bitra.core.jarscene.cachedSettledPile
import com.habittracker.bitra.core.jarscene.settledPile
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.JarSize

/** 병 그림 상자(가로 220 : 세로 300)의 비율. */
private const val STILL_ASPECT = 300f / 220f

/** 병 상자 폭 ÷ 눈에 보이는 병 높이. */
private const val WIDTH_PER_HEIGHT = 1f / (STILL_ASPECT * JarSceneLayout.VISIBLE_JAR_FRACTION)

/** 병 바닥선이 [SealedJarSlot] 아래 끝에서 떨어진 높이. */
internal val JarFoot = 4.dp

/** 병 하나가 차지하는 폭 (콘솔 그림 dp). 폰의 칸에 다섯 병이 꼭 맞게 선다 (2026-12-27 사용자 요청). */
private const val SLOT_WIDTH = 68f

/** 다 들어가지 않을 만큼 병이 많을 때의 폭. 다음 병이 끝에 조금 보여, 옆으로 넘길 수 있음을 알린다. */
private const val PEEK_SLOT_WIDTH = 62f

/** 첫 병과 마지막 병을 칸의 벽에서 띄우는 거리. */
private const val SLOT_MARGIN = 12f

/** 칸의 열린 자리 한가운데에 글줄이 오게 하는 위 여백. */
private const val HINT_TOP = 28f
private val HintInk = Color(0xFFFFF4E2)
private val HintShadow = Shadow(color = Color(0x8C2A190C), offset = Offset(0f, 1f), blurRadius = 6f)

private val ShadeInk = Color(0xFF1E1108)
private val CubbyShade = Brush.verticalGradient(listOf(ShadeInk.copy(alpha = 0.40f), ShadeInk.copy(alpha = 0.20f)))
private const val FOOT_SINK = 0.3f
private const val SHADOW_FADE_MILLIS = 200
private const val SHADOW_CORE = 0.55f
private const val SHADOW_CORE_ALPHA = 0.75f

/**
 * 칸 바닥의 그림자: 옅고 짧게만 둔다 (2026-12-27 사용자 요청). 길면 옆 병에 닿고 칸 끝에서 잘려 보인다.
 * 기울기는 콘솔 그림에서 칸 바닥에 진 햇살의 경계와 같다.
 */
private val CubbyShadows = listOf(
    FootShadow(width = 0.6f, height = 0.12f, shift = 0.03f, alpha = 0.32f),
    FootShadow(width = 0.62f, height = 0.13f, shift = 0.15f, alpha = 0.2f, rise = 0.02f, lean = 13f),
)

/** 가는 선 위에 선 병의 그림자: 바닥이 보이지 않아 옆으로만 번진다. */
internal val LineShadows = listOf(
    FootShadow(width = 0.62f, height = 0.13f, shift = 0.04f, alpha = 0.5f),
    FootShadow(width = 1.1f, height = 0.17f, shift = 0.28f, alpha = 0.36f),
)

/**
 * 다 채워 봉인한 병이 놓이는 콘솔의 열린 칸 (2026-12-23, 벽 선반을 바꿈). 개수 제한 없이 가로로 넘긴다.
 * 비어 있으면 "100알을 모으면 이곳에 보관됩니다" 글줄만 가운데에 보인다.
 */
@Composable
internal fun ShelfRow(
    jars: Int,
    jarSize: JarSize,
    beadStyle: BeadStyle,
    metrics: ConsoleMetrics,
    light: RoomLight,
    modifier: Modifier = Modifier,
    onNextSlotPlace: (Offset) -> Unit = {},
    onOpenJar: (Int) -> Unit = {},
) {
    val density = LocalDensity.current
    val label = if (jars == 0) {
        stringResource(R.string.habit_detail_shelf_empty_label)
    } else {
        pluralStringResource(R.plurals.habit_detail_shelf_label, jars, jars)
    }
    val slot = metrics.at(slotWidth(jars, metrics.kind))
    Box(
        modifier = modifier
            .padding(horizontal = metrics.at(ConsoleArt.CUBBY_SIDE))
            .fillMaxWidth()
            .height(metrics.at(ConsoleArt.CUBBY_FLOOR))
            .semantics { contentDescription = label }
            // 다음 병이 놓일 자리(지금 병들 바로 오른쪽 바닥)를 화면 좌표로 알린다. 봉인 연출의 도착점이다
            .onGloballyPositioned { floor ->
                with(density) {
                    val step = slot.toPx()
                    val left = metrics.at(SLOT_MARGIN).toPx() + jars * step
                    val center = left.coerceAtMost(floor.size.width - step) + step / 2
                    onNextSlotPlace(floor.positionInRoot() + Offset(center, floor.size.height.toFloat()))
                }
            },
    ) {
        if (jars == 0) {
            EmptyShelfHint(
                capacity = jarSize.beads,
                metrics = metrics,
            )
        } else {
            ShelvedJars(
                jars = jars,
                jarSize = jarSize,
                beadStyle = beadStyle,
                metrics = metrics,
                light = light,
                onOpenJar = onOpenJar,
                // 칸 폭을 다 써야 마지막 병의 그림자가 병 상자 끝에서 잘리지 않는다
                modifier = Modifier.align(Alignment.BottomStart).offset(y = JarFoot).fillMaxWidth(),
            )
        }
    }
}

/** 병 하나가 차지하는 폭. 칸에 다 들어가지 않으면 조금 좁혀 다음 병이 엿보이게 한다. */
private fun slotWidth(jars: Int, kind: ConsoleKind): Float {
    val room = kind.width - 2f * (ConsoleArt.CUBBY_SIDE + SLOT_MARGIN)
    return if (jars * SLOT_WIDTH <= room) SLOT_WIDTH else PEEK_SLOT_WIDTH
}

/**
 * 봉인한 병 하나가 서는 칸. [jarHeight] 는 눈에 보이는 병 높이고, [shaded] 면 칸의 그늘을 입힌다.
 * 병 그림 상자는 칸보다 크므로 칸 위에 걸쳐 두고, 병이 칸 맨 위에서 시작하게 올린다.
 */
@Composable
internal fun SealedJarSlot(
    capacity: Int,
    beadStyle: BeadStyle,
    pile: SettledPile?,
    modifier: Modifier = Modifier,
    jarHeight: Dp = DefaultJarHeight,
    shaded: Boolean = false,
    onShow: () -> Unit = {},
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
                onShow = onShow,
                modifier = Modifier
                    .wrapContentSize(Alignment.TopCenter, unbounded = true)
                    .width(box)
                    .offset(y = -boxHeight * (JarSceneLayout.FLOOR_FRACTION - JarSceneLayout.JAR_HEIGHT_FRACTION))
                    .then(if (shaded) Modifier.shadedByCubby() else Modifier),
            )
        }
    }
}

/** 봉인한 병들을 가로로 놓는다. 메인 책장·안내 화면과 같은 사진 병이다. */
@Composable
private fun ShelvedJars(
    jars: Int,
    jarSize: JarSize,
    beadStyle: BeadStyle,
    metrics: ConsoleMetrics,
    light: RoomLight,
    onOpenJar: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val capacity = jarSize.beads
    // 병마다 물리를 돌리지 않도록 미리 쌓아 둔 더미를 함께 쓴다
    val pile by produceState(initialValue = cachedSettledPile(capacity, capacity), capacity) {
        value = settledPile(capacity, capacity)
    }
    val height = metrics.shelvedJarHeight(jarSize)
    val slot = metrics.at(slotWidth(jars, metrics.kind))
    LazyRow(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = metrics.at(SLOT_MARGIN)),
    ) {
        items(jars) { index ->
            // 그림자는 병이 다 나타난 뒤에 따라 나온다 (병 없는 그림자만 먼저 보이지 않게)
            var shown by remember { mutableStateOf(false) }
            val shadow by animateFloatAsState(
                targetValue = if (shown) 1f else 0f,
                animationSpec = tween(SHADOW_FADE_MILLIS),
                label = "footShadow",
            )
            val name = stringResource(R.string.habit_detail_shelf_jar_title, index + 1)
            SealedJarSlot(
                capacity = capacity,
                beadStyle = beadStyle,
                pile = pile,
                jarHeight = height,
                shaded = true,
                onShow = { shown = true },
                // 칸 폭은 병 그림 상자보다 좁다. 상자 양옆의 빈 곳끼리만 겹친다
                modifier = Modifier
                    .jarFootShadow(height, CubbyShadows, shown = { shadow })
                    .litBy(light, near = true)
                    .width(slot)
                    .clickable(role = Role.Button) { onOpenJar(index) }
                    .semantics { contentDescription = name },
            )
        }
    }
}

/** 칸 안은 그늘이라, 벽 앞의 밝은 병 그림을 위에서부터 어둡게 눌러 나무 칸에 어울리게 한다 (2026-12-23 사용자 요청). */
private fun Modifier.shadedByCubby(): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        // 이미 그려진 병 위에만 얹힌다
        drawRect(brush = CubbyShade, blendMode = BlendMode.SrcAtop)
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
        val center = Offset(size.width / 2f + jar * cast.shift, floor - height * FOOT_SINK - jar * cast.rise)
        // 둥근 번짐을 납작하게 눌러 바닥에 눕히고, 해의 반대쪽으로 기울인다
        withTransform({
            rotate(degrees = -cast.lean, pivot = center)
            scale(scaleX = 1f, scaleY = height / width, pivot = center)
        }) {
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

/** 병 높이의 배수로 적은 바닥 그림자 하나. [lean] 은 오른쪽 끝이 뒤(화면 위)로 들리는 각도다. */
@Immutable
internal class FootShadow(
    val width: Float,
    val height: Float,
    val shift: Float,
    val alpha: Float,
    val rise: Float = 0f,
    val lean: Float = 0f,
)

/** 빈 칸: 안쪽 벽과 바닥이 보이는 열린 자리 한가운데에 밝은 글줄만 둔다 (2026-12-24 사용자 요청, 옅은 병 잔상을 뺌). */
@Composable
private fun EmptyShelfHint(capacity: Int, metrics: ConsoleMetrics, modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        // 이 상자는 칸의 윗판부터 병 바닥줄까지다. 보이는 자리의 가운데는 그보다 아래라 위를 비워 맞춘다
        modifier = modifier.fillMaxSize().padding(start = 12.dp, end = 12.dp, top = metrics.at(HINT_TOP)),
    ) {
        Text(
            text = stringResource(R.string.habit_detail_shelf_empty_hint, capacity),
            // 나뭇결 위에서도 또렷하게 옅은 그림자를 받친다
            style = MaterialTheme.typography.bodyMedium.copy(shadow = HintShadow),
            color = HintInk,
            textAlign = TextAlign.Center,
        )
    }
}

/** 메모 시트 머리의 병 크기. */
private val DefaultJarHeight = 46.dp
