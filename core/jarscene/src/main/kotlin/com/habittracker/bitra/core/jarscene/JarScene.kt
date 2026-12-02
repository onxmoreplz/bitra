package com.habittracker.bitra.core.jarscene

import android.view.TextureView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.android.filament.Filament
import com.habittracker.bitra.core.model.BeadPosition
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.physics.Vec3

/**
 * 유리병 3D 장면. [state.beadCount][JarSceneState.beadCount] 가 바뀌면
 * 늘어난 구슬은 위에서 떨어뜨리고, 줄어든 구슬은 빼고, 0이 되면 병을 비운다.
 *
 * 처음 그릴 때 이미 담겨 있는 구슬은 저장된 위치에 놓고(없으면 화면 밖에서 떨어뜨려) 쌓아 둔 뒤 보여준다.
 * 열 때마다 수십 알이 쏟아지지 않게 하기 위해서다.
 *
 * 무더기가 멈출 때마다 [onPileSettle] 로 모든 구슬의 위치를 담은 순서대로 알려준다 (저장은 호출한 쪽의 몫).
 */
@Composable
fun JarScene(
    state: JarSceneState,
    modifier: Modifier = Modifier,
    onPileSettle: (List<BeadPosition>) -> Unit = {},
) {
    // 색 구성은 습관마다 고정이라, 바뀌면 장면을 새로 만든다
    key(state.beadStyle) {
        val view = LocalView.current
        val haptics = remember(view) { ImpactHaptics(view) }
        val sounds = remember(view) { ImpactSounds(view.context.assets) }
        DisposableEffect(sounds) { onDispose { sounds.release() } }
        val simulation = rememberJarSimulation(
            initialBeadCount = state.beadCount,
            initialPositions = { state.restingPositions.map { it?.let { p -> Vec3(p.x, p.y, p.z) } } },
            onImpact = { impact ->
                haptics.onImpact(impact)
                sounds.onImpact(impact)
            },
            onSettle = { positions -> onPileSettle(positions.map { BeadPosition(it.x, it.y, it.z) }) },
        )
        TiltEffect(simulation)
        LaunchedEffect(simulation, state.beadCount) {
            simulation.showBeads(state.beadCount)
        }
        LaunchedEffect(simulation, state.completedJars) {
            simulation.showFilledSlots(state.completedJars)
        }
        JarSceneView(simulation = simulation, beadStyle = state.beadStyle, modifier = modifier)
    }
}

/**
 * Filament 객체는 TextureView와 수명을 같이 한다: factory에서 만들고 onRelease에서 정리한다.
 */
@Composable
internal fun JarSceneView(
    simulation: JarSimulation,
    beadStyle: BeadStyle,
    modifier: Modifier = Modifier,
) {
    val windowView = ImageBitmap.imageResource(R.drawable.window_view)
    AndroidView(
        // 창 너머 풍경. 장면은 투명하게 지워지므로 벽의 창 구멍 자리에만 보인다
        modifier = modifier.drawBehind { drawWindowView(windowView) },
        factory = { context ->
            Filament.init()
            val textureView = TextureView(context)
            val stage = FilamentStage(context, textureView)
            val scene = JarSceneRenderer(stage, context.assets, simulation, beadStyle)
            textureView.tag = FilamentHolder(stage, scene)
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

/** 화면이 앞에 있는 동안(RESUMED)만 기울기 센서를 켠다. 백그라운드에서 배터리를 쓰지 않게. */
@Composable
private fun TiltEffect(simulation: JarSimulation) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(simulation, lifecycleOwner) {
        val sensor = TiltSensor(context, simulation::tilt)
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> sensor.start()
                Lifecycle.Event.ON_PAUSE -> sensor.stop()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) sensor.start()
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            sensor.stop()
        }
    }
}
