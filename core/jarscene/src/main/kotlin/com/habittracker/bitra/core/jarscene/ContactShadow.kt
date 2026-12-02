package com.habittracker.bitra.core.jarscene

import com.google.android.filament.Engine
import com.google.android.filament.EntityManager
import com.google.android.filament.Material
import com.google.android.filament.RenderableManager

private const val MATRIX_SIZE = 16
private const val TX = 12
private const val TY = 13
private const val TZ = 14
private const val FLAT_HALF_HEIGHT = 1e-5f
private const val LIFT = 0.0003f
private const val JAR_SHADOW_HALF = 0.05f
private const val JAR_SHADOW_SOLID = 0.55f
private const val JAR_SHADOW_STRENGTH = 0.35f
private const val TRAY_SHADOW_MARGIN = 0.03f
private const val TRAY_SHADOW_SOLID = 0.5f
private const val TRAY_SHADOW_STRENGTH = 0.4f

/** 접촉 그림자 하나의 모양. 크기와 위치는 m 단위이고, [y] 는 그림자가 깔리는 면의 높이다. */
internal class ShadowSpec(
    val centerX: Float,
    val y: Float,
    val halfX: Float,
    val halfZ: Float,
    /** 어둠이 가장 짙은 안쪽 경계 (타원 반지름 대비 0~1). 그 안쪽은 병·트레이에 가려진다. */
    val solidUntil: Float,
    val strength: Float,
)

/**
 * 병·트레이 아래에 깔리는 부드러운 그림자 판. 실시간 그림자를 끈 뒤 잃은 "놓여 있는 느낌"을 값싸게 되살린다.
 * 판은 장면에 한 번 넣으면 끝이라 프레임마다 드는 비용이 없다.
 */
internal class ContactShadow(
    private val stage: FilamentStage,
    shadowMaterial: Material,
    specs: List<ShadowSpec>,
) {
    private val engine: Engine = stage.engine
    private val entities = EntityManager.get()
    private val uvInMeters = BoxTexture(width = 1f, height = 1f)
    private val meshes = specs.map { boxMesh(engine, it.halfX, FLAT_HALF_HEIGHT, it.halfZ, uvInMeters) }
    private val materials = specs.map { spec ->
        shadowMaterial.createInstance().apply {
            setParameter("halfSize", spec.halfX, spec.halfZ)
            setParameter("fade", spec.solidUntil, spec.strength)
        }
    }
    private val shadowEntities = IntArray(specs.size) { entities.create() }
    private val matrix = FloatArray(MATRIX_SIZE).also { it[0] = 1f; it[5] = 1f; it[10] = 1f; it[15] = 1f }

    init {
        specs.forEachIndexed { i, spec ->
            val entity = shadowEntities[i]
            RenderableManager.Builder(1)
                .boundingBox(meshes[i].boundingBox)
                .geometry(
                    0,
                    RenderableManager.PrimitiveType.TRIANGLES,
                    meshes[i].vertexBuffer,
                    meshes[i].indexBuffer,
                    0,
                    meshes[i].indexCount,
                )
                .material(0, materials[i])
                .castShadows(false)
                .receiveShadows(false)
                .build(engine, entity)
            engine.transformManager.create(entity)
            matrix[TX] = spec.centerX
            matrix[TY] = spec.y
            matrix[TZ] = 0f
            engine.transformManager.setTransform(engine.transformManager.getInstance(entity), matrix)
            stage.scene.addEntity(entity)
        }
    }

    fun destroy() {
        shadowEntities.forEach { entity ->
            stage.scene.removeEntity(entity)
            engine.destroyEntity(entity)
            entities.destroy(entity)
        }
        meshes.forEach { it.destroy(engine) }
        materials.forEach { engine.destroyMaterialInstance(it) }
    }
}

/** 이 장면의 그림자 두 장: 트레이 위의 병 밑, 책상 위의 트레이 밑. */
internal fun sceneShadows(): List<ShadowSpec> = listOf(
    ShadowSpec(0f, LIFT, JAR_SHADOW_HALF, JAR_SHADOW_HALF, JAR_SHADOW_SOLID, JAR_SHADOW_STRENGTH),
    ShadowSpec(
        centerX = TRAY_CENTER_X,
        y = -TRAY_HEIGHT + LIFT,
        halfX = TRAY_HALF_WIDTH + TRAY_SHADOW_MARGIN,
        halfZ = TRAY_HALF_DEPTH + TRAY_SHADOW_MARGIN,
        solidUntil = TRAY_SHADOW_SOLID,
        strength = TRAY_SHADOW_STRENGTH,
    ),
)
