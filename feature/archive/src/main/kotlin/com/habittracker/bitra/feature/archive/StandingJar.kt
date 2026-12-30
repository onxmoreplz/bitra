package com.habittracker.bitra.feature.archive

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.component.litBy
import com.habittracker.bitra.core.designsystem.theme.textDp
import com.habittracker.bitra.core.jarscene.BeadColors
import com.habittracker.bitra.core.jarscene.JarSceneLayout
import com.habittracker.bitra.core.jarscene.JarStill
import com.habittracker.bitra.core.jarscene.cachedSettledPile
import com.habittracker.bitra.core.jarscene.settledPile

/** 돌 위의 병과 그 그림자. [scale] 은 병과 그림자를 함께 키우고 줄이는 배율이다. */
@Composable
internal fun StandingJar(
    jar: ArchivedJarUi,
    images: StoneImages,
    light: RoomLight,
    modifier: Modifier = Modifier,
    scale: Float = 1f,
) {
    val capacity = jar.capacity
    // 병마다 물리를 돌리지 않게 미리 쌓아 둔 더미를 나눠 쓴다. 준비되기 전에는 병을 그리지 않는다
    val pile by produceState(initialValue = cachedSettledPile(capacity, capacity), capacity) {
        value = settledPile(capacity, capacity)
    }
    // 그림자는 병이 다 나타난 뒤에 따라 나온다. 한 번 나타난 병은 스크롤로 돌아와도 바로 보인다
    var shown by rememberSaveable(jar.key) { mutableStateOf(false) }
    val appeared = remember(jar.key) { shown }
    val shade by animateFloatAsState(if (shown) 1f else 0f, tween(SHADE_MILLIS), label = "shade")
    val shadow = images.shadow(capacity)
    val jarHeight = LargeJarHeight * JarSceneLayout.jarScale(capacity) * scale
    val width = jarHeight / (JAR_ASPECT * JarSceneLayout.VISIBLE_JAR_FRACTION)
    val sill = width * JAR_ASPECT * JarSceneLayout.FLOOR_FRACTION
    Box(modifier = modifier.size(ShadowWidth * scale, ShadowHeight * scale)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawArt(image = shadow, topLeft = Offset.Zero, width = size.width, tone = SliceTone(alpha = shade))
        }
        pile?.let {
            JarStill(
                beadCount = capacity,
                beadStyle = jar.beadStyle,
                capacity = capacity,
                sealed = true,
                pile = it,
                skipIntro = appeared,
                footShadow = false,
                beadColors = remember(jar.beadColors, jar.eventBeads) {
                    BeadColors(jar.beadColors ?: jar.beadStyle.colorsFor(capacity), jar.eventBeads)
                },
                onShow = { shown = true },
                // 병 그림의 상자는 이 틀보다 크다. 병 가운데와 밑면을 그림자의 기준점에 맞춘다
                modifier = Modifier
                    .wrapContentSize(Alignment.TopStart, unbounded = true)
                    .offset(
                        x = ShadowCentre * scale - width / 2,
                        y = (ShadowEdge - footLift(capacity)) * scale - sill,
                    )
                    .width(width)
                    .litBy(light, near = true),
            )
        }
    }
}

/** 벽 위에 적는 작은 글. */
@Composable
internal fun WallNote(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium.copy(fontSize = SmallText, lineHeight = SmallLine),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

private val SmallText = 13.textDp
private val SmallLine = 19.textDp

/** 병 그림 상자(가로 220 : 세로 300)의 비율. */
private const val JAR_ASPECT = 300f / 220f
private const val SHADE_MILLIS = 300
