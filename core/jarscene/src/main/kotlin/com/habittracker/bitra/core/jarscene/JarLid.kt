package com.habittracker.bitra.core.jarscene

import com.google.android.filament.Colors
import com.google.android.filament.Engine
import com.google.android.filament.EntityManager
import com.google.android.filament.Material
import com.google.android.filament.RenderableManager
import com.habittracker.bitra.core.physics.JarShape

private const val MATRIX_SIZE = 16
private const val TY = 13
private const val LID_HEIGHT = 0.007f

/** 입구보다 살짝 넓게 덮는다 (유리 두께 + 손끝으로 잡을 턱). */
private const val LID_OVERHANG = 0.0022f
private const val LID_ROUGHNESS = 0.6f
private const val LID_RED = 0.89f
private const val LID_GREEN = 0.78f
private const val LID_BLUE = 0.67f

/**
 * 다 찬 병을 봉인하는 원목 뚜껑: 짧은 원기둥(옆면) + 윗면 원판. 입구 높이에 얹는다.
 * 처음에 만들어 두고 [show] 로 장면에 넣고 뺀다 (구슬과 같은 방식, 프레임 중 생성 없음).
 */
internal class JarLid(
    private val stage: FilamentStage,
    beadMaterial: Material,
    jar: JarShape,
) {
    private val engine: Engine = stage.engine
    private val entities = EntityManager.get()
    private val radius = jar.innerRadiusAt(jar.height) + LID_OVERHANG
    private val material = beadMaterial.createInstance().apply {
        setParameter("baseColor", Colors.RgbType.SRGB, LID_RED, LID_GREEN, LID_BLUE)
        setParameter("roughness", LID_ROUGHNESS)
    }
    private val sideMesh = latheMesh(engine, JarShape(LID_HEIGHT) { radius })
    private val topMesh = annulusMesh(engine, 0f, radius)
    private val side = entities.create()
    private val top = entities.create()
    private var shown = false
    private val matrix = FloatArray(MATRIX_SIZE).also { it[0] = 1f; it[5] = 1f; it[10] = 1f; it[15] = 1f }

    init {
        listOf(side to sideMesh, top to topMesh).forEach { (entity, mesh) ->
            RenderableManager.Builder(1)
                .boundingBox(mesh.boundingBox)
                .geometry(
                    0,
                    RenderableManager.PrimitiveType.TRIANGLES,
                    mesh.vertexBuffer,
                    mesh.indexBuffer,
                    0,
                    mesh.indexCount,
                )
                .material(0, material)
                .castShadows(false)
                .receiveShadows(true)
                .build(engine, entity)
            engine.transformManager.create(entity)
        }
        matrix[TY] = jar.height
        engine.transformManager.setTransform(engine.transformManager.getInstance(side), matrix)
        matrix[TY] = jar.height + LID_HEIGHT
        engine.transformManager.setTransform(engine.transformManager.getInstance(top), matrix)
    }

    fun show(visible: Boolean) {
        if (visible == shown) return
        shown = visible
        if (visible) {
            stage.scene.addEntity(side)
            stage.scene.addEntity(top)
        } else {
            stage.scene.removeEntity(side)
            stage.scene.removeEntity(top)
        }
    }

    fun destroy() {
        listOf(side, top).forEach { entity ->
            stage.scene.removeEntity(entity)
            engine.destroyEntity(entity)
            entities.destroy(entity)
        }
        sideMesh.destroy(engine)
        topMesh.destroy(engine)
        engine.destroyMaterialInstance(material)
    }
}
