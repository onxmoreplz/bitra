package com.habittracker.bitra.feature.hourglass

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.habittracker.bitra.core.designsystem.component.Lamp
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.lampLit
import com.habittracker.bitra.core.designsystem.component.restAtNight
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
    light: RoomLight,
    running: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize().drawBehind { drawRect(light.shade(WallColor)) }) {
        if (art == null) return@Box
        val painter = remember(scene, art) { SandPainter(scene, art) }
        val high = remember(art) { art.high.mirrored() }
        val low = remember(art) { art.low.mirrored() }
        // 밤에는 유리 뒤에 등 하나가 켜져 검은 모래와 유리의 윤곽이 드러난다 (2026-12-28)
        Canvas(modifier = Modifier.fillMaxSize().restAtNight(light).lampLit(light) { scene.lamp() }) {
            drawStill(high, scene, alpha = 1f)
            drawStill(low, scene, alpha = motion.sun.value)
        }
        Canvas(modifier = Modifier.fillMaxSize().graphicsLayer()) {
            with(painter) {
                val moment = SandSlide.at(motion.flip.value)
                val turning = motion.turning
                if (motion.flip.value < 1f && turning != null) {
                    lifted(scene, moment.turned) { drawTurning(turning, moment) }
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

private fun StillScene.lamp() = Lamp(
    center = Offset(centreX, y(GlassShape.HEIGHT * LAMP_HEIGHT)),
    radius = GlassShape.HEIGHT * LAMP_REACH * cm,
)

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
private inline fun DrawScope.lifted(scene: StillScene, degrees: Float, draw: DrawScope.() -> Unit) =
    translate(top = -sin(degrees / HALF_TURN * PI.toFloat()) * LIFT * scene.cm) { draw() }

/**
 * 유리 위아래는 내려다보이는 정도가 달라, 반쯤 돌았을 때 바로 설 그림으로 바꿔 끼운다.
 * 창이 비친 자국은 유리를 따라 돌지 않는다: 돌기 시작하면 사라졌다가 거의 다 돌면 제자리에 다시 비친다.
 */
private fun DrawScope.drawGlass(scene: StillScene, art: StillArt, motion: StageMotion) {
    if (motion.flip.value >= 1f) {
        drawGlass(scene, art.glass, alpha = 1f)
        drawGlass(scene, art.panes, alpha = 1f)
        return
    }
    val degrees = SandSlide.at(motion.flip.value).turned
    val changed = SandPainter.fraction(degrees, CHANGES_FROM, CHANGES_TO)
    lifted(scene, degrees) {
        rotate(degrees, scene.neck) {
            drawGlass(scene, art.glass, 1f - changed)
            drawGlass(scene, art.panes, 1f - SandPainter.fraction(degrees, 0f, SHINES_UNTIL))
        }
        rotate(degrees - HALF_TURN, scene.neck) {
            drawGlass(scene, art.glass, changed)
            drawGlass(scene, art.panes, SandPainter.fraction(degrees, SHINES_FROM, HALF_TURN))
        }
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

/** 그림을 읽는 동안 보이는 벽 색. */
private val WallColor = Color(0xFFD5D1CA)
private const val STREAM_MILLIS = 1_500
private const val LIFT = 1.7f
private const val CHANGES_FROM = 60f
private const val CHANGES_TO = 120f
private const val SHINES_UNTIL = 25f
private const val SHINES_FROM = 150f

/** 유리 뒤의 등: 높이와 빛이 닿는 거리 (유리 높이에 대한 비율). */
private const val LAMP_HEIGHT = 0.42f
private const val LAMP_REACH = 0.72f
