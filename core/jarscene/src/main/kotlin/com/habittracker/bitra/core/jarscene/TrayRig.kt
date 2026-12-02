package com.habittracker.bitra.core.jarscene

import com.google.android.filament.Colors
import com.google.android.filament.Engine
import com.google.android.filament.EntityManager
import com.google.android.filament.Material
import com.google.android.filament.MaterialInstance
import com.google.android.filament.RenderableManager

// 크기는 m 단위. 시안(three.js)의 비율을 물리 병(바닥 반지름 3.2cm)에 맞춰 줄였다.
// 병 바닥 중심이 원점이고, 트레이 윗면이 y = 0 이다.
internal const val TRAY_HEIGHT = 0.0064f
internal const val TRAY_HALF_WIDTH = 0.0655f
internal const val TRAY_HALF_DEPTH = 0.0415f
internal const val TRAY_CENTER_X = 0.021f
private const val RING_INNER_RADIUS = 0.0272f
private const val RING_OUTER_RADIUS = 0.0288f
private const val INLAY_LIFT = 0.0002f
private const val TRAY_BEVEL = 0.0012f
private const val SLOT_X = 0.063f
private const val SLOT_HALF_LENGTH = 0.0135f
private const val SLOT_HALF_THICKNESS = 0.0002f
private const val SLOT_HALF_WIDTH = 0.00175f
private const val SLOT_FIRST_Z = -0.0218f
private const val SLOT_SPACING_Z = 0.0109f
private const val ROD_RADIUS = 0.0022f
private const val ROD_LENGTH = 0.0256f
private const val ROD_SINK = 0.8f
private const val MATRIX_SIZE = 16
private const val TX = 12
private const val TY = 13
private const val TZ = 14
private const val HALF = 0.5f

/** 나뭇결 텍스처 한 장이 덮는 크기 (m). 트레이(13cm)보다 커서 결이 반복돼 보이지 않는다. */
private val WOOD_TEXTURE = BoxTexture(width = 0.20f, height = 0.10f)

/** 트레이 슬롯 수. 다 찬 이후의 처리는 미정 항목이다 (AGENTS.md). */
internal const val SLOT_COUNT = 5

/**
 * 병이 놓이는 원목 트레이와, 완성한 병 수만큼 채워지는 슬롯 막대.
 *
 * 막대는 처음에 슬롯 수만큼 만들어 두고 보이는 수만 장면에 넣고 뺀다 (구슬과 같은 방식).
 * 앞쪽(카메라 가까운 쪽) 슬롯부터 채운다.
 *
 * 트레이 판은 [trayWood] (나뭇결 텍스처 재질)로, 홈과 막대는 [woodMaterial] 의 단색으로 칠한다.
 * [trayWood] 는 만든 쪽이 정리한다.
 */
internal class TrayRig(
    private val stage: FilamentStage,
    woodMaterial: Material,
    private val trayWood: MaterialInstance,
    ringScale: Float = 1f,
) {
    private val engine: Engine = stage.engine
    private val entities = EntityManager.get()

    private val inlay = woodMaterial.color(0.55f, 0.43f, 0.30f)
    private val rodWood = woodMaterial.color(0.66f, 0.51f, 0.35f)

    private val trayHalfSize = floatArrayOf(TRAY_HALF_WIDTH, TRAY_HEIGHT * HALF, TRAY_HALF_DEPTH)
    private val trayMesh = roundedBoxMesh(engine, trayHalfSize, TRAY_BEVEL, WOOD_TEXTURE)
    private val ringMesh = annulusMesh(engine, RING_INNER_RADIUS * ringScale, RING_OUTER_RADIUS * ringScale)
    private val slotMesh = boxMesh(engine, SLOT_HALF_LENGTH, SLOT_HALF_THICKNESS, SLOT_HALF_WIDTH)
    private val rodMesh = rodMesh(engine, ROD_RADIUS, ROD_LENGTH)

    private val trayEntity = entities.create()
    private val ringEntity = entities.create()
    private val slotEntities = IntArray(SLOT_COUNT) { entities.create() }
    private val rodEntities = IntArray(SLOT_COUNT) { entities.create() }
    private val matrix = FloatArray(MATRIX_SIZE).also { it[0] = 1f; it[5] = 1f; it[10] = 1f; it[15] = 1f }
    private var rodsShown = 0

    init {
        add(trayEntity, trayMesh, trayWood, castShadows = true, floatArrayOf(TRAY_CENTER_X, -TRAY_HEIGHT * HALF, 0f))
        add(ringEntity, ringMesh, inlay, castShadows = false, floatArrayOf(0f, INLAY_LIFT, 0f))
        slotEntities.forEachIndexed { i, entity ->
            add(entity, slotMesh, inlay, castShadows = false, floatArrayOf(SLOT_X, SLOT_HALF_THICKNESS, slotZ(i)))
        }
        rodEntities.forEachIndexed { i, entity ->
            build(entity, rodMesh, rodWood, castShadows = true)
            place(entity, SLOT_X, ROD_RADIUS * ROD_SINK, slotZ(i))
        }
    }

    /** 막대를 [count]개 보인다 (슬롯 수를 넘으면 슬롯 수까지만). */
    fun showRods(count: Int) {
        val target = count.coerceIn(0, SLOT_COUNT)
        while (rodsShown < target) stage.scene.addEntity(rodEntities[SLOT_COUNT - 1 - rodsShown++])
        while (rodsShown > target) stage.scene.removeEntity(rodEntities[SLOT_COUNT - rodsShown--])
    }

    fun destroy() {
        (rodEntities + slotEntities + ringEntity + trayEntity).forEach { entity ->
            stage.scene.removeEntity(entity)
            engine.destroyEntity(entity)
            entities.destroy(entity)
        }
        listOf(trayMesh, ringMesh, slotMesh, rodMesh).forEach { it.destroy(engine) }
        listOf(inlay, rodWood).forEach { engine.destroyMaterialInstance(it) }
    }

    private fun slotZ(index: Int) = SLOT_FIRST_Z + index * SLOT_SPACING_Z

    /** [position] 은 (x, y, z). */
    private fun add(entity: Int, mesh: Mesh, material: MaterialInstance, castShadows: Boolean, position: FloatArray) {
        build(entity, mesh, material, castShadows)
        place(entity, position[0], position[1], position[2])
        stage.scene.addEntity(entity)
    }

    private fun build(entity: Int, mesh: Mesh, material: MaterialInstance, castShadows: Boolean) {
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
            .castShadows(castShadows)
            .receiveShadows(true)
            .build(engine, entity)
    }

    private fun place(entity: Int, x: Float, y: Float, z: Float) {
        val transforms = engine.transformManager
        transforms.create(entity)
        matrix[TX] = x
        matrix[TY] = y
        matrix[TZ] = z
        transforms.setTransform(transforms.getInstance(entity), matrix)
    }

    private fun Material.color(r: Float, g: Float, b: Float): MaterialInstance =
        createInstance().apply { setParameter("baseColor", Colors.RgbType.SRGB, r, g, b) }
}
