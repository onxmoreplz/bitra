package com.example.habittracker.beadlab

import android.view.TextureView
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.filament.Filament

/**
 * Filament 3D 병 렌더러. [BeadSimulation] 의 구슬을 그린다.
 * 2D Canvas 렌더러와 비교한 뒤 3D만 남겼다 (2026-11-30). 물리·시뮬레이션은 렌더러 교체와 무관하게 그대로였다 (ARCH-03).
 *
 * Filament 객체는 TextureView와 수명을 같이 한다: factory에서 만들고 onRelease에서 정리한다.
 */
@Composable
internal fun BeadJar3d(simulation: BeadSimulation, modifier: Modifier = Modifier) {
    AndroidView(
        modifier = modifier,
        factory = { context ->
            Filament.init()
            val textureView = TextureView(context)
            val stage = FilamentStage(context, textureView)
            val scene = BeadJarScene(stage, context.assets, simulation)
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
private class FilamentHolder(val stage: FilamentStage, val scene: BeadJarScene) {
    fun destroy() {
        stage.stop()
        scene.destroy()
        stage.destroy()
    }
}
