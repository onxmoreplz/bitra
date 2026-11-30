package com.example.habittracker.beadlab

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.habittracker.core.physics.BeadWorld
import com.example.habittracker.core.physics.JarShape
import kotlin.math.cos
import kotlin.math.sin

private const val TILT_RADIANS = 0.35f
private const val JAR_HEIGHT_FRACTION = 0.62f
private const val FLOOR_FRACTION = 0.86f
private const val PERSPECTIVE = 2.2f
private const val OUTLINE_SAMPLES = 32
private const val DARK_BEAD_RATIO = 72
private const val PERCENT = 100
private const val HASH_MULTIPLIER = -0x61c88647
private const val HIGHLIGHT_OFFSET = 0.32f
private const val HIGHLIGHT_RADIUS = 0.34f
private const val DEPTH_SHADE = 0.25f
private const val HALF = 0.5f
private const val FIELD_OVERLAP_METERS = 0.01f
private const val GLASS_STROKE_DP = 2f
private const val RIM_STROKE_DP = 1.5f
private const val SHINE_X = 0.78f
private const val SHINE_WIDTH = 0.12f
private const val SHINE_TOP = 0.82f
private const val SHINE_HEIGHT = 0.6f
private const val SHINE_CORNER = 0.06f

private val Sky = Color(0xFF6C7394)
private val Field = Color(0xFF8A7C52)
private val DarkBead = Color(0xFF23201D)
private val LightBead = Color(0xFFE6E1D8)
private val Highlight = Color.White.copy(alpha = 0.45f)
private val GlassFill = Color.White.copy(alpha = 0.10f)
private val GlassEdge = Color.White.copy(alpha = 0.85f)
private val GlassShine = Color.White.copy(alpha = 0.35f)
private val Shadow = Color.Black.copy(alpha = 0.22f)

/**
 * 2.5D 병 렌더러 (디버그용). 3D 물리 좌표를 비스듬히 내려다보는 시점으로 투영해 그린다.
 *
 * - 매 프레임 바뀌는 값([BeadSimulation.frame], 구슬 위치)은 그리기 람다 안에서만 읽는다 (CMP-03).
 * - 유리병 외곽 Path는 [drawWithCache] 로 크기가 바뀔 때만 만든다.
 * - 구슬은 z(깊이) 순서로 뒤에서 앞으로 그린다. 정렬은 재사용 IntArray에 삽입 정렬
 *   (프레임 사이에 순서가 거의 안 바뀌어 거의 O(n)).
 */
@Composable
internal fun BeadJarCanvas(simulation: BeadSimulation, modifier: Modifier = Modifier) {
    val depthOrder = remember { DepthOrder(simulation.world.capacity) }
    Spacer(
        modifier = modifier.drawWithCache {
            val projection = Projection(size, simulation.world.jar)
            val glass = projection.jarOutline()
            onDrawBehind {
                simulation.frame // 프레임마다 다시 그리기 위해 Draw 단계에서 읽는다
                drawBackdrop(projection)
                drawPath(glass, GlassFill)
                drawBeads(simulation, projection, depthOrder)
                drawGlassFront(glass, projection)
            }
        },
    )
}

/** 3D(m) → 화면(px) 투영. 카메라는 병 앞쪽 위에서 [TILT_RADIANS] 만큼 내려다본다. */
private class Projection(val size: Size, val jar: JarShape) {
    val scale = size.height * JAR_HEIGHT_FRACTION / jar.height
    val centerX = size.width * HALF
    val floorY = size.height * FLOOR_FRACTION
    private val cosTilt = cos(TILT_RADIANS)
    private val sinTilt = sin(TILT_RADIANS)

    fun screenX(x: Float, z: Float) = centerX + x * scale * depthScale(z)
    fun screenY(y: Float, z: Float) = floorY - (y * cosTilt - z * sinTilt) * scale
    fun depthScale(z: Float) = 1f + z * PERSPECTIVE
    fun ellipseHeight(radius: Float) = radius * sinTilt * scale

    fun jarOutline(): Path = Path().apply {
        for (k in 0..OUTLINE_SAMPLES) {
            val y = jar.height * k / OUTLINE_SAMPLES
            val px = centerX - jar.innerRadiusAt(y) * scale
            if (k == 0) moveTo(px, screenY(y, 0f)) else lineTo(px, screenY(y, 0f))
        }
        for (k in OUTLINE_SAMPLES downTo 0) {
            val y = jar.height * k / OUTLINE_SAMPLES
            lineTo(centerX + jar.innerRadiusAt(y) * scale, screenY(y, 0f))
        }
        close()
    }
}

/** 구슬 인덱스를 z 오름차순(먼 것 먼저)으로 정렬해 두는 재사용 버퍼. */
private class DepthOrder(capacity: Int) {
    val indices = IntArray(capacity) { it }

    fun sort(count: Int, positions: FloatArray) {
        for (i in 0 until count) indices[i] = i
        for (i in 1 until count) {
            val current = indices[i]
            val depth = positions[current * BeadWorld.AXES + 2]
            var j = i - 1
            while (j >= 0 && positions[indices[j] * BeadWorld.AXES + 2] > depth) {
                indices[j + 1] = indices[j]
                j--
            }
            indices[j + 1] = current
        }
    }
}

private fun DrawScope.drawBackdrop(projection: Projection) {
    drawRect(Sky)
    drawRect(Field, topLeft = Offset(0f, projection.floorY - projection.scale * FIELD_OVERLAP_METERS))
    val floorRadiusMeters = projection.jar.innerRadiusAt(0f)
    val floorRadius = floorRadiusMeters * projection.scale
    val floorHalfHeight = projection.ellipseHeight(floorRadiusMeters)
    drawOval(
        color = Shadow,
        topLeft = Offset(projection.centerX - floorRadius, projection.floorY - floorHalfHeight),
        size = Size(floorRadius * 2f, floorHalfHeight * 2f),
    )
}

private fun DrawScope.drawBeads(simulation: BeadSimulation, projection: Projection, order: DepthOrder) {
    val world = simulation.world
    val count = world.beadCount
    val positions = simulation.positions
    world.copyPositionsInto(positions)
    order.sort(count, positions)
    val maxDepth = projection.jar.innerRadiusAt(projection.jar.height * HALF)
    for (n in 0 until count) {
        val i = order.indices[n]
        val x = positions[i * BeadWorld.AXES]
        val y = positions[i * BeadWorld.AXES + 1]
        val z = positions[i * BeadWorld.AXES + 2]
        val radius = world.beadRadius * projection.scale * projection.depthScale(z)
        val center = Offset(projection.screenX(x, z), projection.screenY(y, z))
        val shade = 1f - DEPTH_SHADE * (1f - (z / maxDepth + 1f) * HALF)
        val base = if (isDarkBead(i)) DarkBead else LightBead
        val shaded = base.copy(red = base.red * shade, green = base.green * shade, blue = base.blue * shade)
        drawCircle(shaded, radius, center)
        drawCircle(
            Highlight,
            radius * HIGHLIGHT_RADIUS,
            Offset(center.x - radius * HIGHLIGHT_OFFSET, center.y - radius * HIGHLIGHT_OFFSET),
        )
    }
}

private fun DrawScope.drawGlassFront(glass: Path, projection: Projection) {
    drawPath(glass, GlassEdge, style = Stroke(width = GLASS_STROKE_DP * density))
    val jar = projection.jar
    val rimRadius = jar.innerRadiusAt(jar.height) * projection.scale
    val rimHeight = projection.ellipseHeight(jar.innerRadiusAt(jar.height))
    val rimY = projection.screenY(jar.height, 0f)
    drawOval(
        color = GlassEdge,
        topLeft = Offset(projection.centerX - rimRadius, rimY - rimHeight),
        size = Size(rimRadius * 2f, rimHeight * 2f),
        style = Stroke(width = RIM_STROKE_DP * density),
    )
    val middleRadius = jar.innerRadiusAt(jar.height * HALF) * projection.scale
    drawRoundRect(
        color = GlassShine,
        topLeft = Offset(
            x = projection.centerX - middleRadius * SHINE_X,
            y = projection.screenY(jar.height * SHINE_TOP, 0f),
        ),
        size = Size(middleRadius * SHINE_WIDTH, jar.height * SHINE_HEIGHT * projection.scale),
        cornerRadius = CornerRadius(middleRadius * SHINE_CORNER),
    )
}

/** 구슬마다 고정된 색 (인덱스 해시로 약 72%는 검정, 나머지는 흰색). 영상 속 구슬 비율. 2D·3D 렌더러가 공유한다. */
internal fun isDarkBead(index: Int): Boolean = ((index * HASH_MULTIPLIER) ushr 1) % PERCENT < DARK_BEAD_RATIO
