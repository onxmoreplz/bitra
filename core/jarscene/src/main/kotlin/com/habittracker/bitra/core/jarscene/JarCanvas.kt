package com.habittracker.bitra.core.jarscene

import android.content.res.Resources
import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.model.BeadColor
import com.habittracker.bitra.core.physics.BeadWorld
import java.lang.ref.SoftReference
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first

// 병 그림(jar_glass.webp, 640×1000)의 기준점. 그림 픽셀 좌표다. 2026-12-16 넓은 입구 병으로 바꿈 (scripts/jar/reshape_jar_glass.py)
private const val IMG_HEIGHT = 1000f
private const val IMG_CENTER_X = 320f

/** 병 안쪽 바닥 타원의 가운데 높이. 구슬이 쌓이는 바닥이다. */
private const val IMG_FLOOR_Y = 905f

/**
 * 구슬을 그림 위로 올리는 양 (그림 픽셀). 앞쪽 구슬이 비스듬한 시점 때문에 병 바닥 타원의 앞 가장자리 아래로
 * 내려가 유리 바닥을 뚫은 것처럼 보였다 (2026-12-09, 실기기. 20 으로 올렸다가 상세 화면에서 아직 뚫려 보여 34, 2026-12-10 맨 아래 줄이 앞쪽 유리 테두리 아래로 가려져 56).
 * 2026-12-16 우유병의 두꺼운 바닥 유리로 안쪽 바닥(IMG_FLOOR_Y)을 30px 올린 뒤에도 56 을 그대로 둬 구슬이 바닥에서 한 알쯤 떠 보였다:
 * 새 바닥 타원에 맞춰 8 로 내림.
 */
private const val BEAD_LIFT = 8f

/** 병 밑면이 창턱에 닿는 높이. 장면의 바닥선([JarSceneLayout.FLOOR_FRACTION])에 놓는다. */
private const val IMG_SILL_Y = 980f

/** 가장 넓은 곳의 안쪽 반지름 (유리 두께를 뺀 값). 물리 병의 가장 넓은 반지름이 이 폭에 대응한다. */
private const val IMG_INNER_HALF_WIDTH = 239f
private const val IMG_RIM_Y = 38f

private const val WIDEST_FROM_FLOOR = 0.3f

/** 위에서 비스듬히 내려다보는 각도의 sin 값. 가까운(z+) 구슬이 조금 아래로 보인다. */
private const val TILT = 0.12f

/** 장면 높이 중 병 그림이 차지하는 비율. */
private const val JAR_HEIGHT_FRACTION = JarSceneLayout.JAR_HEIGHT_FRACTION
private const val SPRITE_SCALE = 1.04f
private const val TINT_LEVELS = 8
private const val FAR_BRIGHTNESS = 0.86f
private const val SHADOW_ALPHA = 0.18f
private const val SHADOW_SCALE = 0.95f
private const val SHADOW_DX = 0.12f
private const val SHADOW_DY = 0.16f
private const val VARIANT_STEP = 7
private const val HALF = 0.5f

/** 구슬이 다 멈춘 뒤 지시선이 나타나는 시간. 떨어지는 동안에는 그리지 않는다 (2026-12-18). */
private const val OVERLAY_FADE_MILLIS = 400f
private const val OVERLAY_NANOS_PER_MILLI = 1_000_000f

/** 방금 담은 구슬의 빛: 뒤에 번지는 따뜻한 빛과 구슬 둘레의 옅은 테 (2026-12-18). */
private const val GLOW_RADIUS = 1.9f
private const val GLOW_ALPHA = 0.7f
private const val RING_RADIUS = 1.05f
private const val RING_WIDTH = 0.1f
private const val RING_ALPHA = 0.9f
private val GlowColor = Color(0xFFFFDC96)
private val RingLight = Color(0xFFFFFAE6)
private val RingWarm = Color(0xFFF0B964)

/** 더미 윗면 지시선: 병 안쪽 벽의 점에서 오른쪽으로 뻗고 끝에 글줄을 놓는다. */
private val CalloutColor = Color(0xFF8E8780)
private val CalloutLine = 22.dp
private val CalloutGap = 6.dp
private val CalloutEdge = 12.dp
private val CalloutDot = 2.5.dp
private val CalloutStroke = 1.dp
private val CalloutDash = 3.dp
private val CalloutDashGap = 3.dp
private val CalloutActionGap = 12.dp
private val CalloutActionRowGap = 2.dp
private val CalloutActionTouch = 14.dp

/**
 * 코르크 마개 그림(`jar_cork.webp`, `scripts/cork/make_cork.py`)은 병 그림 픽셀의 2배로 그려져 있다.
 * 윗판 아래 타원의 가운데(그림에서 108px)가 병 입구 테두리 타원의 가운데에 오게 놓는다.
 */
private const val CORK_SCALE = 0.5f

/**
 * 넓은 입구 병(2026-12-16)은 입구가 이전 물방울형 병의 1.6배라, 마개를 가로로 그만큼 넓힌다.
 * 입구 테두리 타원은 세로 두께가 그대로라 마개 높이는 조금만 키운다.
 */
private const val CORK_WIDEN = 1.45f
private const val CORK_HEIGHTEN = 1.15f
private const val CORK_CAP_BOTTOM_Y = 108f
private const val CORK_SINK = 4f
private const val CORK_DROP_FRACTION = 0.9f
private const val CORK_FADE_SPEED = 3f
private val SillShadowColor = Color(0xFF5A4630)
private const val SHADOW_LAYERS = 4
private const val SHADOW_LAYER_ALPHA = 0.07f
private const val SHADOW_WIDTH = 1.16f
private const val SHADOW_SHIFT = 0.05f
private const val SHADOW_LAYER_STEP = 0.14f
private const val SHADOW_FLATTEN = 0.16f

/** 그림자 타원 가운데를 병 밑면 높이보다 올려, 병 바닥 둘레에 맞게 한다. */
private const val SILL_SHADOW_RISE = 8f

/** 더미 윗면 지시선 옆에 쓸 글줄과 글 모양. */
internal class Callout(
    val text: String,
    val style: TextStyle,
    val measurer: TextMeasurer,
    val actions: List<String> = emptyList(),
)

/** 병 그림과 구슬 그림(나무 6장, 흰색 3장). 구슬은 빛이 왼쪽 위에서 오는 그림이라 돌리거나 뒤집지 않는다. */
internal class JarArt(
    val glass: ImageBitmap,
    val glassBack: ImageBitmap,
    val glassFront: ImageBitmap,
    val cork: ImageBitmap,
    private val wood: Array<ImageBitmap>,
    private val white: Array<ImageBitmap>,
) {
    fun bead(color: BeadColor, index: Int): ImageBitmap {
        val set = if (color == BeadColor.WOOD) wood else white
        return set[(index * VARIANT_STEP) % set.size]
    }
}

/**
 * 병 그림은 병마다 따로 디코딩하지 않고 한 벌을 나눠 쓴다 (2026-12-17): 병 하나가 약 10MB 의 같은 그림을 디코딩해,
 * 목록에서 새 줄이 나타날 때마다 메인 스레드가 멈췄다. 메모리가 모자라면 시스템이 거둘 수 있게 SoftReference 로 쥔다.
 */
private object JarArtCache {
    private var cached: SoftReference<JarArt>? = null

    @Synchronized
    fun get(resources: Resources): JarArt {
        cached?.get()?.let { return it }
        fun load(id: Int) = BitmapFactory.decodeResource(resources, id).asImageBitmap()
        val art = JarArt(
            glass = load(R.drawable.jar_glass),
            glassBack = load(R.drawable.jar_glass_back),
            glassFront = load(R.drawable.jar_glass_front),
            cork = load(R.drawable.jar_cork),
            wood = intArrayOf(
                R.drawable.bead_wood_1, R.drawable.bead_wood_2, R.drawable.bead_wood_3,
                R.drawable.bead_wood_4, R.drawable.bead_wood_5, R.drawable.bead_wood_6,
            ).map(::load).toTypedArray(),
            white = intArrayOf(R.drawable.bead_white_1, R.drawable.bead_white_2, R.drawable.bead_white_3)
                .map(::load).toTypedArray(),
        )
        cached = SoftReference(art)
        return art
    }
}

@Composable
private fun rememberJarArt(): JarArt {
    val resources = LocalContext.current.applicationContext.resources
    return remember(resources) { JarArtCache.get(resources) }
}

/** 물리 좌표(m) → 화면 좌표. 병 그림을 장면 가운데 아래쪽에 놓고 그 그림에 맞춘다. */
internal class JarProjection {
    private var left = 0f
    private var top = 0f
    var scale = 1f
        private set
    private var metersToImage = 1f
    var beadRadius = 0f
        private set

    fun update(
        size: Size,
        world: BeadWorld,
        heightFraction: Float = JAR_HEIGHT_FRACTION,
        floorFraction: Float = JarSceneLayout.FLOOR_FRACTION,
    ) {
        scale = size.height * heightFraction / IMG_HEIGHT
        left = size.width * HALF - IMG_CENTER_X * scale
        top = size.height * floorFraction - IMG_SILL_Y * scale
        val widest = world.jar.innerRadiusAt(world.jar.height * WIDEST_FROM_FLOOR)
        metersToImage = IMG_INNER_HALF_WIDTH / widest
        beadRadius = world.beadRadius * metersToImage * scale
    }

    fun imageX(px: Float) = left + px * scale
    fun imageY(py: Float) = top + py * scale
    fun screenX(x: Float) = imageX(IMG_CENTER_X + x * metersToImage)
    fun screenY(y: Float, z: Float) = imageY(IMG_FLOOR_Y - BEAD_LIFT + (z * TILT - y) * metersToImage)
}

/**
 * 가장 나중에 담은 구슬(번호 = 구슬 수)의 한가운데에 점을 찍고, 병 벽 밖 오른쪽으로 가는 선 끝에 [callout] 글줄을 쓴다.
 * 장면 오른쪽이 모자라면 선을 줄이고, 구슬 가장자리까지도 못 뻗으면 그리지 않는다.
 * 구슬 위치는 직전에 [JarPainter] 의 구슬 그리기 가 채운 [positions] 다.
 */
private fun DrawScope.drawCallout(painter: JarPainter, world: BeadWorld, positions: FloatArray, callout: Callout) {
    val projection = painter.projection
    val alpha = painter.overlayAlpha
    val hits = painter.actionHits
    val latest = (world.beadCount - 1) * BeadWorld.AXES
    val y = positions[latest + 1]
    val dotX = projection.screenX(positions[latest])
    val dotY = projection.screenY(y, positions[latest + 2])
    val wallX = projection.screenX(world.jar.innerRadiusAt(y))
    val layout = callout.measurer.measure(callout.text, callout.style, maxLines = 1)
    val actionStyle = callout.style.copy(textDecoration = TextDecoration.Underline)
    val actions = callout.actions.map { callout.measurer.measure(it, actionStyle, maxLines = 1) }
    val actionGap = CalloutActionGap.toPx()
    val actionsWidth = if (actions.isEmpty()) 0f else actions.sumOf { it.size.width } + actionGap * (actions.size - 1)
    val gap = CalloutGap.toPx()
    val room = size.width - CalloutEdge.toPx() - gap - maxOf(layout.size.width.toFloat(), actionsWidth)
    val endX = minOf(maxOf(wallX, dotX + projection.beadRadius) + CalloutLine.toPx(), room)
    if (endX < dotX + projection.beadRadius + gap) return
    val ink = CalloutColor.copy(alpha = alpha)
    drawLine(
        ink,
        Offset(dotX, dotY),
        Offset(endX, dotY),
        CalloutStroke.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(CalloutDash.toPx(), CalloutDashGap.toPx())),
    )
    drawCircle(ink, CalloutDot.toPx(), Offset(dotX, dotY))
    val textX = endX + gap
    drawText(layout, color = ink, topLeft = Offset(textX, dotY - layout.size.height * HALF))
    // 글줄 아래의 누를 수 있는 글. 눌림 영역은 글보다 넉넉하게 잡아 기록해 둔다
    var x = textX
    val rowTop = dotY + layout.size.height * HALF + CalloutActionRowGap.toPx()
    val touch = CalloutActionTouch.toPx()
    actions.forEach { action ->
        drawText(action, color = ink, topLeft = Offset(x, rowTop))
        hits += Rect(x - touch, rowTop - touch, x + action.size.width + touch, rowTop + action.size.height + touch)
        x += action.size.width + actionGap
    }
}

/**
 * 병 그림 위에 구슬을 얹어 그린다. 구슬 위치는 3D 물리([JarSimulation.world])를 그대로 쓰고,
 * 뒤(z-)에 있는 것부터 그려 앞 구슬이 가리게 한다. 멀리 있는 구슬은 조금 어둡다.
 * 유리는 맨 위에 그려 구슬이 병 안에 있는 것처럼 보이게 한다.
 */
internal class JarPainter(private val art: JarArt, capacity: Int) {
    internal val projection = JarProjection()

    /** 이번 프레임에 빛을 줄 구슬 번호 (없으면 -1). [draw] 가 채운다. */
    private var highlighted = -1

    /** 이번 프레임에 그려진 지시선 아래 글의 눌림 영역 (순서는 [Callout.actions]). [draw] 가 채운다. 안 보이면 비어 있다. */
    val actionHits = ArrayList<Rect>(2)

    /** 지시선이 보이는 정도 (0~1). [JarSceneView] 가 구슬이 멈춘 뒤 서서히 올린다. 빛은 떨어지는 때부터 켠다. */
    var overlayAlpha = 0f
    private val order = IntArray(capacity)
    private val tints = Array(TINT_LEVELS) { level ->
        val b = FAR_BRIGHTNESS + (1f - FAR_BRIGHTNESS) * level / (TINT_LEVELS - 1)
        ColorFilter.tint(Color(b, b, b), BlendMode.Modulate)
    }

    fun draw(
        scope: DrawScope,
        simulation: JarSimulation,
        paint: BeadPaint,
        callout: Callout? = null,
        highlightLatest: Boolean = false,
    ) {
        // 프레임 번호와 색 버전을 그리기 단계에서 읽어, 바뀔 때마다 다시 그려지게 한다 (CMP-03)
        if (simulation.frame < 0L || paint.version < 0) return
        val world = simulation.world
        projection.update(scope.size, world)
        actionHits.clear()
        with(scope) {
            drawSillShadow()
            drawGlassBack(world.beadCount)
            highlighted = if (highlightLatest) simulation.latestDropped else -1
            drawBeads(world, simulation.positions, paint, simulation.previousPositions, simulation.renderAlpha)
            drawGlassFront(world.beadCount)
            val calloutReady = overlayAlpha > 0f && simulation.settled
            if (callout != null && calloutReady && world.beadCount > 0) {
                drawCallout(this@JarPainter, world, simulation.positions, callout)
            }
            if (simulation.lidShown) drawLid(simulation.lidProgress)
        }
    }

    /**
     * 멈춘 병 한 장을 그린다 (위젯 비트맵용, 2026-12-10). 병이 [size] 를 꽉 채우도록 [heightFraction]·[floorFraction] 으로 맞춘다.
     * 프레임 루프가 없어서 위치 버퍼를 한 번 만들어 쓰고, 뚜껑은 그리지 않는다.
     */
    fun drawStill(scope: DrawScope, world: BeadWorld, paint: BeadPaint, heightFraction: Float, floorFraction: Float) {
        projection.update(scope.size, world, heightFraction, floorFraction)
        with(scope) {
            drawSillShadow()
            drawGlassBack(world.beadCount)
            drawBeads(world, FloatArray(world.capacity * BeadWorld.AXES), paint, null, 1f)
            drawGlassFront(world.beadCount)
        }
    }

    /** 병 밑의 부드러운 그림자: 겹쳐 그린 타원이 바깥으로 갈수록 옅어진다. 빛이 왼쪽 위라 살짝 오른쪽으로 번진다. */
    private fun DrawScope.drawSillShadow() {
        val full = projection.scale * IMG_INNER_HALF_WIDTH * 2f * SHADOW_WIDTH
        val cx = projection.imageX(IMG_CENTER_X) + full * SHADOW_SHIFT
        val cy = projection.imageY(IMG_SILL_Y - SILL_SHADOW_RISE)
        repeat(SHADOW_LAYERS) { layer ->
            val w = full * (1f - layer * SHADOW_LAYER_STEP)
            val h = w * SHADOW_FLATTEN
            drawOval(
                SillShadowColor.copy(alpha = SHADOW_LAYER_ALPHA),
                Offset(cx - w * HALF, cy - h * HALF),
                Size(w, h),
            )
        }
    }

    private fun DrawScope.drawBeads(
        world: BeadWorld,
        positions: FloatArray,
        paint: BeadPaint,
        previous: FloatArray?,
        alpha: Float,
    ) {
        val count = world.beadCount
        world.copyPositionsInto(positions)
        if (previous != null && alpha < 1f) {
            for (k in 0 until count * BeadWorld.AXES) positions[k] = previous[k] + (positions[k] - previous[k]) * alpha
        }
        sortByDepth(count, positions)
        val depth = world.jar.innerRadiusAt(world.jar.height * WIDEST_FROM_FLOOR)
        for (n in 0 until count) {
            val i = order[n]
            val z = positions[i * BeadWorld.AXES + 2]
            val level = (((z / depth) * HALF + HALF) * (TINT_LEVELS - 1)).roundToInt().coerceIn(0, TINT_LEVELS - 1)
            drawBead(
                art.bead(paint.colorAt(i), i),
                Offset(
                    projection.screenX(positions[i * BeadWorld.AXES]),
                    projection.screenY(positions[i * BeadWorld.AXES + 1], z),
                ),
                tints[level],
                glow = if (i == highlighted) 1f else 0f,
            )
        }
    }

    private fun DrawScope.drawBead(image: ImageBitmap, center: Offset, tint: ColorFilter, glow: Float = 0f) {
        val r = projection.beadRadius
        if (glow > 0f) {
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(GlowColor.copy(alpha = GLOW_ALPHA * glow), GlowColor.copy(alpha = 0f)),
                    center = center,
                    radius = r * GLOW_RADIUS,
                ),
                radius = r * GLOW_RADIUS,
                center = center,
            )
        }
        drawCircle(
            Color.Black.copy(alpha = SHADOW_ALPHA),
            r * SHADOW_SCALE,
            Offset(center.x + r * SHADOW_DX, center.y + r * SHADOW_DY),
        )
        val d = (r * 2f * SPRITE_SCALE).roundToInt()
        drawImage(
            image = image,
            dstOffset = IntOffset((center.x - d * HALF).roundToInt(), (center.y - d * HALF).roundToInt()),
            dstSize = IntSize(d, d),
            colorFilter = tint,
            filterQuality = FilterQuality.Medium,
        )
        if (glow > 0f) {
            // 왼쪽 위(빛 오는 쪽)는 밝은 크림, 오른쪽 아래로 갈수록 따뜻한 호박빛인 테
            drawCircle(
                brush = Brush.linearGradient(
                    listOf(RingLight.copy(alpha = RING_ALPHA * glow), RingWarm.copy(alpha = RING_ALPHA * glow)),
                    start = Offset(center.x - r, center.y - r),
                    end = Offset(center.x + r, center.y + r),
                ),
                radius = r * RING_RADIUS,
                center = center,
                style = Stroke(width = r * RING_WIDTH),
            )
        }
    }

    /** z가 작은(뒤쪽) 구슬이 앞에 오도록 [order] 를 정렬한다. 삽입 정렬이면 100알도 한 프레임에 충분하다. */
    private fun sortByDepth(count: Int, positions: FloatArray) {
        for (i in 0 until count) order[i] = i
        for (i in 1 until count) {
            val moving = order[i]
            val key = positions[moving * BeadWorld.AXES + 2]
            var j = i - 1
            while (j >= 0 && positions[order[j] * BeadWorld.AXES + 2] > key) {
                order[j + 1] = order[j]
                j--
            }
            order[j + 1] = moving
        }
    }

    /**
     * 구슬 뒤에 그리는 유리. 병 그림을 앞·뒤 두 장으로 나눠(`scripts/jar/split_jar_glass.py`) 바닥 안쪽 테가
     * 구슬을 가리지 않게 한다 (2026-12-14). 구슬이 없는 곳에서는 두 장이 겹쳐 원본과 같게 보인다.
     */
    private fun DrawScope.drawGlassBack(beadCount: Int) {
        if (beadCount > 0) drawGlassImage(art.glassBack)
    }

    /** 구슬 앞에 그리는 유리: 병 옆벽과 옅은 반사. 구슬이 없으면 원본 병 그림을 그대로 그린다. */
    private fun DrawScope.drawGlassFront(beadCount: Int) {
        drawGlassImage(if (beadCount > 0) art.glassFront else art.glass)
    }

    private fun DrawScope.drawGlassImage(image: ImageBitmap) {
        val s = projection.scale
        drawImage(
            image = image,
            dstOffset = IntOffset(projection.imageX(0f).roundToInt(), projection.imageY(0f).roundToInt()),
            dstSize = IntSize((image.width * s).roundToInt(), (image.height * s).roundToInt()),
            filterQuality = FilterQuality.Medium,
        )
    }

    /** 다 찬 병을 막는 코르크 마개: 입구 테두리에 얹힌 윗판과, 입구 안으로 들어간 몸통. */
    private fun DrawScope.drawLid(progress: Float) {
        val s = projection.scale * CORK_SCALE
        val dstSize = IntSize(
            (art.cork.width * s * CORK_WIDEN).roundToInt(),
            (art.cork.height * s * CORK_HEIGHTEN).roundToInt(),
        )
        val x = projection.imageX(IMG_CENTER_X) - dstSize.width / 2f
        // 마개는 위에서 내려와 입구에 앉는다: 처음엔 빠르다가 닫힐수록 느려지고(ease-out), 내려오는 동안 서서히 나타난다
        val eased = 1f - (1f - progress) * (1f - progress) * (1f - progress)
        val lift = (1f - eased) * dstSize.height * CORK_DROP_FRACTION
        val y = projection.imageY(IMG_RIM_Y + CORK_SINK) - CORK_CAP_BOTTOM_Y * s * CORK_HEIGHTEN - lift
        drawImage(
            image = art.cork,
            dstOffset = IntOffset(x.roundToInt(), y.roundToInt()),
            dstSize = dstSize,
            alpha = (progress * CORK_FADE_SPEED).coerceAtMost(1f),
            filterQuality = FilterQuality.High,
        )
    }
}

/**
 * 2D 그림 병 장면. 3D 물리 결과를 병 그림 위에 겹쳐 그린다 (2026-12-09, Filament 대체).
 * 첫 프레임은 미리 쌓아 둔 구슬이 준비된 뒤에 알린다.
 */
@Composable
internal fun JarSceneView(
    simulation: JarSimulation,
    paint: BeadPaint,
    modifier: Modifier = Modifier,
    onFirstFrame: () -> Unit = {},
    callout: Callout? = null,
    highlightLatest: Boolean = false,
    onCalloutAction: (Int) -> Unit = {},
) {
    val art = rememberJarArt()
    val currentCallout by rememberUpdatedState(callout)
    var overlay by remember { mutableFloatStateOf(0f) }
    val wantsOverlay = callout != null
    // 지시선은 구슬이 다 멈춘 뒤에만 서서히 띄운다 (빛은 떨어지는 때부터). 다시 움직이면 바로 거둔다
    LaunchedEffect(simulation, wantsOverlay) {
        if (!wantsOverlay) return@LaunchedEffect
        snapshotFlow { simulation.settled }.collectLatest { settled ->
            overlay = 0f
            if (!settled) return@collectLatest
            var start = -1L
            while (overlay < 1f) {
                val now = withFrameNanos { it }
                if (start < 0L) start = now
                overlay = ((now - start) / OVERLAY_NANOS_PER_MILLI / OVERLAY_FADE_MILLIS).coerceIn(0f, 1f)
            }
        }
    }
    val painter = remember(art, simulation) { JarPainter(art, simulation.world.capacity) }
    val currentOnFirstFrame by rememberUpdatedState(onFirstFrame)
    LaunchedEffect(simulation) {
        if (simulation.targetBeadCount > 0) snapshotFlow { simulation.frame }.first { it > 0L }
        withFrameNanos { }
        currentOnFirstFrame()
    }
    // 이 모듈은 foundation 없이 ui 만 쓰므로 Canvas 대신 크기만 차지하는 Layout 에 그린다
    val drawn = modifier.drawBehind {
        painter.overlayAlpha = overlay
        painter.draw(this, simulation, paint, currentCallout, highlightLatest)
    }
    val currentAction = rememberUpdatedState(onCalloutAction)
    val tappable = drawn.calloutActions(painter, callout?.actions.orEmpty(), currentAction)
    Layout(modifier = tappable) { _, constraints ->
        layout(constraints.maxWidth, constraints.maxHeight) {}
    }
}

/**
 * 지시선 아래 글([labels])을 누를 수 있게 한다. 눌렀다 뗀 곳이 같은 글이면 [action] 에 순서를 알리고,
 * 그 밖의 터치는 건드리지 않는다. 눌림 영역은 [painter] 가 그릴 때 채운다. 같은 동작을 접근성 동작으로도 준다.
 */
private fun Modifier.calloutActions(painter: JarPainter, labels: List<String>, action: State<(Int) -> Unit>): Modifier =
    pointerInput(painter) {
        awaitPointerEventScope {
            var pressed = -1
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull() ?: continue
                val index = painter.actionHits.indexOfFirst { it.contains(change.position) }
                when (event.type) {
                    PointerEventType.Press -> pressed = index
                    PointerEventType.Release -> {
                        if (pressed >= 0 && pressed == index) {
                            change.consume()
                            action.value(index)
                        }
                        pressed = -1
                    }
                    else -> Unit
                }
            }
        }
    }.semantics {
        customActions = labels.mapIndexed { index, label ->
            CustomAccessibilityAction(label) {
                action.value(index)
                true
            }
        }
    }
