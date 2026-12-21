package com.habittracker.bitra.core.jarscene

import android.view.TextureView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.filament.Filament
import com.habittracker.bitra.core.model.BeadPosition
import com.habittracker.bitra.core.physics.Vec3

/**
 * 유리병 3D 장면. [state.beadCount][JarSceneState.beadCount] 가 바뀌면
 * 늘어난 구슬은 위에서 떨어뜨리고, 줄어든 구슬은 빼고, 0이 되면 병을 비운다.
 *
 * 처음 그릴 때 이미 담겨 있는 구슬은 저장된 위치에 놓고(없으면 화면 밖에서 떨어뜨려) 쌓아 둔 뒤 보여준다.
 * 열 때마다 수십 알이 쏟아지지 않게 하기 위해서다.
 *
 * 무더기가 멈출 때마다 [onPileSettle] 로 모든 구슬의 위치를 담은 순서대로 알려준다 (저장은 호출한 쪽의 몫).
 * 장면이 첫 프레임을 그리면 [onFirstFrame] 으로 알린다. 그 전까지는 화면이 비어 있으므로
 * 호출한 쪽은 그동안 로딩 표시를 두었다가 이때 장면으로 넘어가면 된다.
 */
@Composable
fun JarScene(
    state: JarSceneState,
    modifier: Modifier = Modifier,
    onPileSettle: (List<BeadPosition>) -> Unit = {},
    onFirstFrame: () -> Unit = {},
    calloutStyle: TextStyle = TextStyle.Default,
    onCalloutAction: (Int) -> Unit = {},
) {
    val currentOnFirstFrame by rememberUpdatedState(onFirstFrame)
    // 병 크기는 습관마다 고정이라, 바뀌면 장면을 새로 만든다. 색은 장면을 그대로 두고 다시 칠한다
    key(state.beadCapacity) {
        val paint = remember { BeadPaint(state.beadColors) }
        SideEffect { paint.colors = state.beadColors }
        val measurer = rememberTextMeasurer()
        val view = LocalView.current
        val haptics = remember(view) { ImpactHaptics(view) }
        // 소리가 꺼진 장면(목록의 병)은 SoundPool 을 만들지 않는다 (2026-12-17, 병마다 만들어 메인 스레드가 막혔다)
        val sounds = remember(view, state.soundsEnabled) {
            if (state.soundsEnabled) ImpactSounds(view.context.assets) else null
        }
        DisposableEffect(sounds) { onDispose { sounds?.release() } }
        // 설정이 바뀌어도 장면을 새로 만들지 않도록 최신 값만 읽는다
        val hapticsEnabled by rememberUpdatedState(state.hapticsEnabled)
        val simulation = rememberJarSimulation(
            initialBeadCount = state.beadCount,
            capacity = state.beadCapacity,
            initialPositions = { state.restingPositions.map { it?.let { p -> Vec3(p.x, p.y, p.z) } } },
            onImpact = { impact ->
                if (hapticsEnabled) haptics.onImpact(impact)
                sounds?.onImpact(impact)
            },
            onSettle = { positions -> onPileSettle(positions.map { BeadPosition(it.x, it.y, it.z) }) },
        )
        LaunchedEffect(simulation, state.beadCount) {
            simulation.showBeads(state.beadCount)
        }
        LaunchedEffect(simulation, state.sealed) {
            // 이미 닫힌 채 열린 병은 바로 보이고, 화면에서 닫히는 순간만 위에서 내려온다
            if (state.sealed && simulation.frame > 0L) simulation.closeLid() else simulation.showLid(state.sealed)
        }
        JarSceneView(
            simulation = simulation,
            paint = paint,
            onFirstFrame = { currentOnFirstFrame() },
            modifier = modifier,
            callout = state.calloutLabel?.let { Callout(it, calloutStyle, measurer, state.calloutActions) },
            highlightLatest = state.highlightLatest,
            onCalloutAction = onCalloutAction,
        )
    }
}

/**
 * 3D(Filament) 병 장면. 2026-12-09 2D 그림 렌더러([JarSceneView])로 바꾸면서 쓰지 않는다.
 * 실기기에서 2D를 확인할 때까지 되돌릴 수 있게 남겨 둔다.
 * Filament 객체는 TextureView와 수명을 같이 한다: factory에서 만들고 onRelease에서 정리한다.
 */
@Composable
internal fun FilamentJarSceneView(
    simulation: JarSimulation,
    paint: BeadPaint,
    modifier: Modifier = Modifier,
    onFirstFrame: () -> Unit = {},
) {
    AndroidView(
        // 장면은 투명하게 지워지므로 뒤에 깐 JarSceneBackdrop(창가 사진) 위에 병·구슬만 얹힌다
        modifier = modifier,
        factory = { context ->
            Filament.init()
            val textureView = TextureView(context)
            val stage = FilamentStage(context, textureView)
            val scene = JarSceneRenderer(stage, context.assets, simulation, paint)
            textureView.tag = FilamentHolder(stage, scene)
            stage.onFirstFrame = onFirstFrame
            stage.start()
            textureView
        },
        onRelease = { textureView ->
            (textureView.tag as? FilamentHolder)?.destroy()
            textureView.tag = null
        },
    )
}

/** 장면 → 스테이지 순서로 정리해야 해서 둘을 함께 들고 있는다. */
private class FilamentHolder(val stage: FilamentStage, val scene: JarSceneRenderer) {
    fun destroy() {
        stage.stop()
        scene.destroy()
        stage.destroy()
    }
}
