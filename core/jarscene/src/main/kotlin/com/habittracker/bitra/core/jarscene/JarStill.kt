package com.habittracker.bitra.core.jarscene

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import com.habittracker.bitra.core.model.BeadColor
import com.habittracker.bitra.core.model.BeadPosition
import com.habittracker.bitra.core.model.BeadStyle
import kotlin.math.roundToInt

/**
 * 소리·진동 없이 조용히 쌓아 보여주는 병 한 개 (2026-12-09). 안내·참여 화면처럼 병 그림이 설명의 일부일 때 쓴다.
 * 상세 화면과 같은 2D 유리병·구슬 그림이라 어디서나 병이 같게 보인다. 너비만 주면 높이는 병 비율로 정해진다.
 * 구슬은 처음 그릴 때 물리로 쌓아 둔 뒤 보여준다 — 목록처럼 병이 많은 곳에는 쓰지 않는다.
 */
@Composable
fun JarStill(
    beadCount: Int,
    beadStyle: BeadStyle,
    modifier: Modifier = Modifier,
    capacity: Int = DEFAULT_CAPACITY,
    sealed: Boolean = false,
    restingPositions: List<BeadPosition?> = emptyList(),
) {
    val state = remember(beadCount, beadStyle, capacity, sealed, restingPositions) {
        JarSceneState(
            beadCount = beadCount,
            beadColors = List(beadCount) { colorAt(beadStyle, it) },
            beadCapacity = capacity,
            sealed = sealed,
            restingPositions = restingPositions,
            soundsEnabled = false,
            hapticsEnabled = false,
        )
    }
    JarScene(state = state, modifier = modifier.jarStillSize())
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
private const val JAR_STILL_ASPECT = 220f / 300f
