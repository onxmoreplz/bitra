package com.habittracker.bitra.core.jarscene

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import com.habittracker.bitra.core.model.BeadColor
import com.habittracker.bitra.core.model.EventBead
import com.habittracker.bitra.core.model.BeadStyle
import kotlinx.coroutines.flow.first
import kotlin.math.roundToInt

/**
 * 소리·진동 없이 조용히 쌓아 보여주는 병 한 개 (2026-12-09). 안내·참여 화면처럼 병 그림이 설명의 일부일 때 쓴다.
 * 상세 화면과 같은 2D 유리병·구슬 그림이라 어디서나 병이 같게 보인다. 너비만 주면 높이는 병 비율로 정해진다.
 * 구슬은 처음 그릴 때 물리로 쌓아 둔 뒤 보여준다 — 목록처럼 병이 많은 곳에는 쓰지 않는다.
 *
 * 구슬이 쌓이기 전에는 병을 그리지 않는다 (2026-12-10). 빈 병이 먼저 보였다가 구슬이 갑자기 생기면 어색해서,
 * 준비되는 동안은 [loading] 을 보이고 준비되면 병이 서서히 나타나며 [loading] 은 사라진다.
 */
@Composable
fun JarStill(
    beadCount: Int,
    beadStyle: BeadStyle,
    modifier: Modifier = Modifier,
    capacity: Int = DEFAULT_CAPACITY,
    sealed: Boolean = false,
    pile: SettledPile? = null,
    loading: (@Composable () -> Unit)? = null,
    /** 병이 다 나타난 뒤 한 번 알린다. 병이 준비된 뒤에 화면을 넘기려는 곳에서 쓴다. */
    onShow: () -> Unit = {},
    /**
     * 이미 한 번 나타난 병이라 로딩과 서서히 나타나는 연출 없이 바로 보인다 (2026-12-18).
     * 목록에서 스크롤로 화면 밖에 나갔다 돌아온 병이 매번 로딩을 다시 보이던 것을 막는다.
     */
    skipIntro: Boolean = false,
    /** 병 밑의 옅은 그늘을 그릴지. 빛에 맞춘 병 그림자를 밖에서 따로 깔면 끈다 ([JarSceneState.footShadow]). */
    footShadow: Boolean = true,
    /** 구슬마다의 색. 함께 채운 병이나 기념일 구슬이 든 병처럼 [beadStyle] 만으로 정해지지 않을 때만 준다. */
    beadColors: BeadColors? = null,
) {
    val state = remember(beadCount, beadStyle, capacity, sealed, pile, footShadow, beadColors) {
        JarSceneState(
            beadCount = beadCount,
            beadColors = beadColors?.colors ?: List(beadCount) { colorAt(beadStyle, it) },
            eventBeads = beadColors?.events.orEmpty(),
            beadCapacity = capacity,
            sealed = sealed,
            restingPositions = pile?.positions.orEmpty(),
            soundsEnabled = false,
            hapticsEnabled = false,
            footShadow = footShadow,
            beadScale = STILL_BEAD_SCALE,
        )
    }
    var ready by remember(capacity) { mutableStateOf(skipIntro) }
    val fade = rememberFade(visible = ready, startVisible = skipIntro)
    val currentOnShown by rememberUpdatedState(onShow)
    LaunchedEffect(fade) {
        snapshotFlow { fade.value }.first { it >= 1f }
        currentOnShown()
    }
    Stack(modifier = modifier.jarStillSize()) {
        JarScene(
            state = state,
            onFirstFrame = { ready = true },
            modifier = Modifier.graphicsLayer { alpha = fade.value },
        )
        if (loading != null) {
            Stack(modifier = Modifier.graphicsLayer { alpha = 1f - fade.value }) { loading() }
        }
    }
}

/** 병에 든 구슬마다의 색과 기념일 구슬의 자리, 담은 순서 (List 를 인자로 받으면 Compose 가 안정성을 못 안다). */
@Immutable
data class BeadColors(val colors: List<BeadColor>, val events: Map<Int, EventBead> = emptyMap())

/** 0에서 1(또는 반대)로 [FADE_MILLIS] 동안 부드럽게 바뀌는 값. 그리기 단계에서만 읽는다 (CMP-03). */
private class Fade(initial: Float) {
    private var current by mutableFloatStateOf(initial)
    val value: Float get() = current

    suspend fun animateTo(target: Float) {
        val start = current
        if (start == target) return
        var startNanos = -1L
        while (current != target) {
            withFrameNanos { now ->
                if (startNanos < 0) startNanos = now
                val progress = ((now - startNanos) / (FADE_MILLIS * NANOS_PER_MILLI)).coerceIn(0f, 1f)
                current = start + (target - start) * progress
            }
        }
    }
}

@Composable
private fun rememberFade(visible: Boolean, startVisible: Boolean): Fade {
    val fade = remember { Fade(if (startVisible) 1f else 0f) }
    LaunchedEffect(visible) { fade.animateTo(if (visible) 1f else 0f) }
    return fade
}

/** 같은 크기로 겹쳐 놓는다 (이 모듈은 foundation 의 Box 를 쓰지 않는다). */
@Composable
private fun Stack(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        val fixed = Constraints.fixed(constraints.maxWidth, constraints.maxHeight)
        val placeables = measurables.map { it.measure(fixed) }
        layout(constraints.maxWidth, constraints.maxHeight) { placeables.forEach { it.place(0, 0) } }
    }
}

/** 정해진 너비에 병 그림의 가로세로 비율로 높이를 맞춘다 (foundation 의 aspectRatio 를 쓰지 않으려고 직접 잰다). */
private fun Modifier.jarStillSize(): Modifier = layout { measurable, constraints ->
    val width = if (constraints.hasBoundedWidth) constraints.maxWidth else constraints.minWidth
    val height = (width / JAR_STILL_ASPECT).roundToInt()
    val placeable = measurable.measure(Constraints.fixed(width, height))
    layout(width, height) { placeable.place(0, 0) }
}

private fun colorAt(style: BeadStyle, index: Int): BeadColor = when (style) {
    BeadStyle.WHITE -> BeadColor.WHITE
    BeadStyle.WOOD -> BeadColor.WOOD
    BeadStyle.ALTERNATING -> if (index % 2 == 0) BeadColor.WOOD else BeadColor.WHITE
}

private const val DEFAULT_CAPACITY = 100
private const val FADE_MILLIS = 220
private const val NANOS_PER_MILLI = 1_000_000f
private const val JAR_STILL_ASPECT = 220f / 300f
