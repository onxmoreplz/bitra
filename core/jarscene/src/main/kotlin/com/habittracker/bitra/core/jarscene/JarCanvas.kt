package com.habittracker.bitra.core.jarscene

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.habittracker.bitra.core.model.BeadColor
import com.habittracker.bitra.core.physics.BeadWorld
import kotlinx.coroutines.flow.first
import kotlin.math.roundToInt

// 병 그림(jar_glass.webp, 639×1000)의 기준점. 그림 픽셀 좌표다.
private const val IMG_HEIGHT = 1000f
private const val IMG_CENTER_X = 288.5f

/** 병 안쪽 바닥 타원의 가운데 높이. 구슬이 쌓이는 바닥이다. */
private const val IMG_FLOOR_Y = 935f

/**
 * 구슬을 그림 위로 올리는 양 (그림 픽셀). 앞쪽 구슬이 비스듬한 시점 때문에 병 바닥 타원의 앞 가장자리 아래로
 * 내려가 유리 바닥을 뚫은 것처럼 보였다 (2026-12-09, 실기기. 20 으로 올렸다가 상세 화면에서 아직 뚫려 보여 34, 2026-12-10 맨 아래 줄이 앞쪽 유리 테두리 아래로 가려져 56).
 */
private const val BEAD_LIFT = 56f

/** 병 밑면이 창턱에 닿는 높이. 장면의 바닥선([JarSceneLayout.FLOOR_FRACTION])에 놓는다. */
private const val IMG_SILL_Y = 980f

/** 가장 넓은 곳의 안쪽 반지름 (유리 두께를 뺀 값). 물리 병의 가장 넓은 반지름이 이 폭에 대응한다. */
private const val IMG_INNER_HALF_WIDTH = 258f
private const val IMG_RIM_Y = 38f

/** 바닥 유리 띠의 윗선(그림 픽셀)과, 띠의 가운데를 구슬 뒤로 보낼 때 벽에서 안으로 남기는 폭. */
private const val BASE_BAND_TOP = 880f
private const val BASE_WALL_KEEP = 24f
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

/**
 * 코르크 마개 그림(`jar_cork.webp`, `scripts/cork/make_cork.py`)은 병 그림 픽셀의 2배로 그려져 있다.
 * 윗판 아래 타원의 가운데(그림에서 108px)가 병 입구 테두리 타원의 가운데에 오게 놓는다.
 */
private const val CORK_SCALE = 0.5f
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

/** 병 그림과 구슬 그림(나무 6장, 흰색 3장). 구슬은 빛이 왼쪽 위에서 오는 그림이라 돌리거나 뒤집지 않는다. */
internal class JarArt(
    val glass: ImageBitmap,
    val cork: ImageBitmap,
    private val wood: Array<ImageBitmap>,
    private val white: Array<ImageBitmap>,
) {
    fun bead(color: BeadColor, index: Int): ImageBitmap {
        val set = if (color == BeadColor.WOOD) wood else white
        return set[(index * VARIANT_STEP) % set.size]
    }
}

@Composable
private fun rememberJarArt(): JarArt {
    val glass = ImageBitmap.imageResource(R.drawable.jar_glass)
    val cork = ImageBitmap.imageResource(R.drawable.jar_cork)
    val wood = arrayOf(
        ImageBitmap.imageResource(R.drawable.bead_wood_1),
        ImageBitmap.imageResource(R.drawable.bead_wood_2),
        ImageBitmap.imageResource(R.drawable.bead_wood_3),
        ImageBitmap.imageResource(R.drawable.bead_wood_4),
        ImageBitmap.imageResource(R.drawable.bead_wood_5),
        ImageBitmap.imageResource(R.drawable.bead_wood_6),
    )
    val white = arrayOf(
        ImageBitmap.imageResource(R.drawable.bead_white_1),
        ImageBitmap.imageResource(R.drawable.bead_white_2),
        ImageBitmap.imageResource(R.drawable.bead_white_3),
    )
    return remember(glass) { JarArt(glass, cork, wood, white) }
}

/** 물리 좌표(m) → 화면 좌표. 병 그림을 장면 가운데 아래쪽에 놓고 그 그림에 맞춘다. */
private class JarProjection {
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
 * 병 그림 위에 구슬을 얹어 그린다. 구슬 위치는 3D 물리([JarSimulation.world])를 그대로 쓰고,
 * 뒤(z-)에 있는 것부터 그려 앞 구슬이 가리게 한다. 멀리 있는 구슬은 조금 어둡다.
 * 유리는 맨 위에 그려 구슬이 병 안에 있는 것처럼 보이게 한다.
 */
internal class JarPainter(private val art: JarArt, capacity: Int) {
    private val projection = JarProjection()
    private val order = IntArray(capacity)
    private val tints = Array(TINT_LEVELS) { level ->
        val b = FAR_BRIGHTNESS + (1f - FAR_BRIGHTNESS) * level / (TINT_LEVELS - 1)
        ColorFilter.tint(Color(b, b, b), BlendMode.Modulate)
    }

    fun draw(scope: DrawScope, simulation: JarSimulation, paint: BeadPaint) {
        // 프레임 번호와 색 버전을 그리기 단계에서 읽어, 바뀔 때마다 다시 그려지게 한다 (CMP-03)
        if (simulation.frame < 0L || paint.version < 0) return
        val world = simulation.world
        projection.update(scope.size, world)
        with(scope) {
            drawSillShadow()
            drawGlassFloor(world.beadCount)
            drawBeads(world, simulation.positions, paint, simulation.previousPositions, simulation.renderAlpha)
            drawGlass(world.beadCount)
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
            drawGlassFloor(world.beadCount)
            drawBeads(world, FloatArray(world.capacity * BeadWorld.AXES), paint, null, 1f)
            drawGlass(world.beadCount)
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
            )
        }
    }

    private fun DrawScope.drawBead(image: ImageBitmap, center: Offset, tint: ColorFilter) {
        val r = projection.beadRadius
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
     * 병 그림 중 바닥 띠의 가운데(구슬이 앉는 유리 바닥)는 구슬 뒤에 먼저 그린다 (2026-12-10).
     * 전에는 이 부분을 구슬 위에 옅게 덮어 그려서, 맨 아래 줄 구슬이 유리 바닥에 가려 뿌옇게 보였다.
     * 양옆 벽과 위쪽은 그대로 구슬 앞에 그린다 ([drawGlass]). 구슬이 없을 때는 병 전체를 [drawGlass] 가 그린다.
     */
    private fun DrawScope.drawGlassFloor(beadCount: Int) {
        if (beadCount <= 0) return
        val s = projection.scale
        val offset = IntOffset(projection.imageX(0f).roundToInt(), projection.imageY(0f).roundToInt())
        val dst = IntSize((art.glass.width * s).roundToInt(), (art.glass.height * s).roundToInt())
        val bandTop = projection.imageY(BASE_BAND_TOP)
        val left = projection.imageX(IMG_CENTER_X - IMG_INNER_HALF_WIDTH + BASE_WALL_KEEP)
        val right = projection.imageX(IMG_CENTER_X + IMG_INNER_HALF_WIDTH - BASE_WALL_KEEP)
        clipRect(left, bandTop, right, size.height) { drawGlassImage(art, offset, dst) }
    }

    /** 구슬 앞에 그리는 유리: 위쪽과 바닥 띠 양옆 벽. 바닥 띠의 가운데는 [drawGlassFloor] 가 구슬 뒤에 그렸다. */
    private fun DrawScope.drawGlass(beadCount: Int) {
        val s = projection.scale
        val offset = IntOffset(projection.imageX(0f).roundToInt(), projection.imageY(0f).roundToInt())
        val dst = IntSize((art.glass.width * s).roundToInt(), (art.glass.height * s).roundToInt())
        if (beadCount <= 0) {
            drawGlassImage(art, offset, dst)
            return
        }
        val bandTop = projection.imageY(BASE_BAND_TOP)
        val left = projection.imageX(IMG_CENTER_X - IMG_INNER_HALF_WIDTH + BASE_WALL_KEEP)
        val right = projection.imageX(IMG_CENTER_X + IMG_INNER_HALF_WIDTH - BASE_WALL_KEEP)
        clipRect(0f, 0f, size.width, bandTop) { drawGlassImage(art, offset, dst) }
        clipRect(0f, bandTop, left, size.height) { drawGlassImage(art, offset, dst) }
        clipRect(right, bandTop, size.width, size.height) { drawGlassImage(art, offset, dst) }
    }

    /** 다 찬 병을 막는 코르크 마개: 입구 테두리에 얹힌 윗판과, 입구 안으로 들어간 몸통. */
    private fun DrawScope.drawLid(progress: Float) {
        val s = projection.scale * CORK_SCALE
        val dstSize = IntSize((art.cork.width * s).roundToInt(), (art.cork.height * s).roundToInt())
        val x = projection.imageX(IMG_CENTER_X) - dstSize.width / 2f
        // 마개는 위에서 내려와 입구에 앉는다: 처음엔 빠르다가 닫힐수록 느려지고(ease-out), 내려오는 동안 서서히 나타난다
        val eased = 1f - (1f - progress) * (1f - progress) * (1f - progress)
        val lift = (1f - eased) * dstSize.height * CORK_DROP_FRACTION
        val y = projection.imageY(IMG_RIM_Y + CORK_SINK) - CORK_CAP_BOTTOM_Y * s - lift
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
) {
    val art = rememberJarArt()
    val painter = remember(art, simulation) { JarPainter(art, simulation.world.capacity) }
    val currentOnFirstFrame by rememberUpdatedState(onFirstFrame)
    LaunchedEffect(simulation) {
        if (simulation.targetBeadCount > 0) snapshotFlow { simulation.frame }.first { it > 0L }
        withFrameNanos { }
        currentOnFirstFrame()
    }
    // 이 모듈은 foundation 없이 ui 만 쓰므로 Canvas 대신 크기만 차지하는 Layout 에 그린다
    Layout(modifier = modifier.drawBehind { painter.draw(this, simulation, paint) }) { _, constraints ->
        layout(constraints.maxWidth, constraints.maxHeight) {}
    }
}

private fun DrawScope.drawGlassImage(art: JarArt, offset: IntOffset, dst: IntSize) {
    drawImage(image = art.glass, dstOffset = offset, dstSize = dst, filterQuality = FilterQuality.Medium)
}
