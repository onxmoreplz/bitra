package com.example.habittracker.beadlab

import android.content.Context
import android.view.Choreographer
import android.view.Surface
import android.view.TextureView
import com.google.android.filament.Camera
import com.google.android.filament.Engine
import com.google.android.filament.EntityManager
import com.google.android.filament.Renderer
import com.google.android.filament.Scene
import com.google.android.filament.SwapChain
import com.google.android.filament.View
import com.google.android.filament.Viewport
import com.google.android.filament.android.DisplayHelper
import com.google.android.filament.android.UiHelper

private const val FOV_DEGREES = 30.0
private const val NEAR_METERS = 0.01
private const val FAR_METERS = 10.0

/**
 * Filament 엔진, 렌더러, 화면(TextureView) 연결과 렌더 루프를 맡는다. 무엇을 그릴지는 모른다.
 *
 * - 배경을 투명하게 지워(Compose가 그린 하늘·풀밭이 비침) 2D 화면과 같은 배경을 공유한다.
 * - [needsRender] 가 false이고 화면 크기도 안 바뀌었으면 그 프레임은 렌더링하지 않는다.
 *   구슬이 잠든 동안(PHY-04) GPU를 쓰지 않기 위해서다.
 */
internal class FilamentStage(context: Context, private val textureView: TextureView) : Choreographer.FrameCallback {

    val engine: Engine = Engine.create()
    val scene: Scene = engine.createScene()
    private val cameraEntity = EntityManager.get().create()
    val camera: Camera = engine.createCamera(cameraEntity)

    private val renderer: Renderer = engine.createRenderer()
    private val view: View = engine.createView()
    private val uiHelper = UiHelper(UiHelper.ContextErrorPolicy.DONT_CHECK)
    private val displayHelper = DisplayHelper(context)
    private var swapChain: SwapChain? = null
    private var dirty = true

    /** 매 vsync마다 호출된다. 장면이 바뀌었으면 true를 돌려준다. */
    var needsRender: () -> Boolean = { false }

    init {
        view.setScene(scene)
        view.setCamera(camera)
        view.setBlendMode(View.BlendMode.TRANSLUCENT)
        view.setAntiAliasing(View.AntiAliasing.FXAA)
        val msaa = view.multiSampleAntiAliasingOptions
        msaa.enabled = true
        view.setMultiSampleAntiAliasingOptions(msaa)
        val clear = renderer.clearOptions
        clear.clear = true
        renderer.setClearOptions(clear)
        uiHelper.setOpaque(false)
        uiHelper.setRenderCallback(SurfaceCallback())
        uiHelper.attachTo(textureView)
    }

    fun start() {
        dirty = true
        Choreographer.getInstance().postFrameCallback(this)
    }

    fun stop() {
        Choreographer.getInstance().removeFrameCallback(this)
    }

    override fun doFrame(frameTimeNanos: Long) {
        Choreographer.getInstance().postFrameCallback(this)
        // needsRender()는 물리 위치를 장면에 반영하는 일도 하므로 매 프레임 먼저 호출한다.
        val changed = needsRender()
        val chain = swapChain?.takeIf { uiHelper.isReadyToRender && (changed || dirty) } ?: return
        if (renderer.beginFrame(chain, frameTimeNanos)) {
            renderer.render(view)
            renderer.endFrame()
            dirty = false
        }
    }

    /** 장면 내용([BeadJarScene])을 먼저 정리한 뒤 호출한다. */
    fun destroy() {
        stop()
        uiHelper.detach()
        engine.destroyRenderer(renderer)
        engine.destroyView(view)
        engine.destroyScene(scene)
        engine.destroyCameraComponent(cameraEntity)
        EntityManager.get().destroy(cameraEntity)
        engine.destroy()
    }

    private inner class SurfaceCallback : UiHelper.RendererCallback {
        override fun onNativeWindowChanged(surface: Surface) {
            swapChain?.let { engine.destroySwapChain(it) }
            swapChain = engine.createSwapChain(surface, uiHelper.swapChainFlags)
            textureView.display?.let { displayHelper.attach(renderer, it) }
            dirty = true
        }

        override fun onDetachedFromSurface() {
            displayHelper.detach()
            swapChain?.let {
                engine.destroySwapChain(it)
                engine.flushAndWait()
            }
            swapChain = null
        }

        override fun onResized(width: Int, height: Int) {
            view.setViewport(Viewport(0, 0, width, height))
            camera.setProjection(FOV_DEGREES, width.toDouble() / height, NEAR_METERS, FAR_METERS, Camera.Fov.VERTICAL)
            dirty = true
        }
    }
}
