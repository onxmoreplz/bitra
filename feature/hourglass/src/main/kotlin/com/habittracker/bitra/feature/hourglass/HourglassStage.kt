package com.habittracker.bitra.feature.hourglass

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * 벽과 돌, 그 위의 모래시계. 뒤에서부터 정물 그림, 모래, 떨어지는 줄기, 유리 그림 순으로 겹친다.
 * 겹마다 따로 그려, 초마다 바뀌는 모래가 큰 배경 그림을 다시 그리게 하지 않는다.
 */
@Composable
internal fun HourglassStage(
    scene: StillScene,
    art: StillArt?,
    motion: StageMotion,
    breath: Breath,
    running: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize().background(WallColor)) {
        if (art == null) return@Box
        val painter = remember(scene, art) { SandPainter(scene, art) }
        val glow = remember(scene) { scene.glow() }
        val high = remember(art) { art.high.mirrored() }
        val low = remember(art) { art.low.mirrored() }
        Canvas(modifier = Modifier.fillMaxSize().graphicsLayer()) {
            drawStill(high, scene, alpha = 1f)
            drawStill(low, scene, alpha = motion.sun.value)
        }
        Canvas(modifier = Modifier.fillMaxSize().graphicsLayer()) {
            // 벽에만 번진다: 돌 앞면까지 밝아지면 화면 전체가 깜박이는 것처럼 보인다
            clipRect(bottom = scene.ledge) { drawRect(glow, alpha = breath.light.value) }
        }
        Canvas(modifier = Modifier.fillMaxSize().graphicsLayer()) {
            with(painter) {
                if (motion.flip.value < 1f) {
                    lifted(scene, motion.flip.value) {
                        drawTurning(motion.upper.value, motion.flip.value * SandPainter.HALF_TURN)
                    }
                } else {
                    drawHeap(motion.lower.value)
                    drawHeld(motion.upper.value)
                }
            }
        }
        if (running) Stream(scene, art, motion)
        Canvas(modifier = Modifier.fillMaxSize().graphicsLayer()) { drawGlass(scene, art, motion) }
    }
}

/** 떨어지는 줄기만 매 프레임 다시 그린다. 화면이 보이지 않으면 멈춘다. */
@Composable
private fun Stream(scene: StillScene, art: StillArt, motion: StageMotion, modifier: Modifier = Modifier) {
    val stream = remember(scene, art) { SandStream(scene, art) }
    val clock by rememberInfiniteTransition(label = "sand").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(STREAM_MILLIS, easing = LinearEasing)),
        label = "stream",
    )
    Canvas(modifier = modifier.fillMaxSize().graphicsLayer()) {
        if (motion.flip.value < 1f || motion.upper.value <= 0f) return@Canvas
        with(stream) { drawStream(SandShape.peak(motion.lower.value), clock, motion.pour.value) }
    }
}

/** 그림이 화면보다 좁으면 가장자리를 거울처럼 이어 벽과 돌이 끊기지 않게 한다. */
private fun ImageBitmap.mirrored() = ShaderBrush(ImageShader(this, TileMode.Mirror, TileMode.Mirror))

private fun DrawScope.drawStill(picture: ShaderBrush, scene: StillScene, alpha: Float) {
    if (alpha <= 0f) return
    val frame = if (scene.wide) WideFrame else PhoneFrame
    val zoom = scene.unit / frame.px
    val left = scene.centreX - frame.left * scene.unit
    val top = scene.ledge - frame.above * scene.unit
    withTransform({
        translate(left, top)
        scale(zoom, zoom, Offset.Zero)
    }) {
        drawRect(picture, Offset(-left / zoom, -top / zoom), Size(size.width / zoom, size.height / zoom), alpha)
    }
}

/** 도는 동안 바닥 모서리가 돌에 닿지 않게 살짝 들린다. */
private inline fun DrawScope.lifted(scene: StillScene, flip: Float, draw: DrawScope.() -> Unit) =
    translate(top = -sin(flip * PI.toFloat()) * LIFT * scene.cm) { draw() }

/** 유리 위아래는 내려다보이는 정도가 달라, 거의 다 돌았을 때 바로 선 그림으로 바꿔 끼운다. */
private fun DrawScope.drawGlass(scene: StillScene, art: StillArt, motion: StageMotion) {
    val flip = motion.flip.value
    if (flip >= 1f) {
        drawGlass(scene, art.glass, alpha = 1f)
        return
    }
    val degrees = flip * SandPainter.HALF_TURN
    val changed = SandPainter.fraction(degrees, CHANGES_FROM, CHANGES_TO)
    lifted(scene, flip) {
        rotate(degrees, scene.neck) { drawGlass(scene, art.glass, 1f - changed) }
        rotate(degrees - SandPainter.HALF_TURN, scene.neck) { drawGlass(scene, art.glass, changed) }
    }
}

private fun DrawScope.drawGlass(scene: StillScene, glass: ImageBitmap, alpha: Float) {
    if (alpha <= 0f) return
    drawImage(
        image = glass,
        dstOffset = IntOffset(
            (scene.centreX - GLASS_HALF * scene.unit).roundToInt(),
            (scene.ledge - GLASS_ABOVE * scene.unit).roundToInt(),
        ),
        dstSize = IntSize((GLASS_HALF * 2 * scene.unit).roundToInt(), (GLASS_TALL * scene.unit).roundToInt()),
        alpha = alpha,
    )
}

/** 숨을 들이쉴 때 유리 뒤의 벽에 번지는 빛. */
private fun StillScene.glow(): Brush = Brush.radialGradient(
    0f to Color.White.copy(alpha = 0.55f),
    GLOW_MIDDLE to Color.White.copy(alpha = 0.22f),
    1f to Color.Transparent,
    center = Offset(centreX - GLOW_ASIDE * unit, neck.y),
    radius = GLOW_REACH * unit,
)

/** 그림을 읽는 동안 보이는 벽 색. */
private val WallColor = Color(0xFFD5D1CA)
private const val STREAM_MILLIS = 1_500
private const val GLOW_ASIDE = 24f
private const val GLOW_REACH = 400f
private const val GLOW_MIDDLE = 0.45f
private const val LIFT = 1.7f
private const val CHANGES_FROM = 120f
private const val CHANGES_TO = 172f
