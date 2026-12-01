package com.habittracker.bitra.core.jarscene

import com.google.android.filament.Colors
import com.google.android.filament.Engine
import com.google.android.filament.EntityManager
import com.google.android.filament.Material
import com.google.android.filament.MaterialInstance
import com.google.android.filament.RenderableManager

/*
 * 방의 치수 (m). 트레이 윗면이 y = 0, 책상 윗면이 y = -TRAY_HEIGHT 이다.
 * 카메라는 +z 쪽에서 -z 쪽을 내려다보므로 벽은 트레이 뒤 -z 에 세운다.
 */
private const val ROOM_HALF_SIZE = 2f
private const val DESK_HALF_THICKNESS = 0.01f
private const val MATRIX_SIZE = 16
private const val TX = 12
private const val TY = 13
private const val TZ = 14

private val DESK_SRGB = floatArrayOf(0.93f, 0.92f, 0.90f)

private enum class Surface { DESK }

/** 상자 하나. half 는 반 길이, center 는 중심 (둘 다 x, y, z). */
private class Piece(val half: FloatArray, val center: FloatArray, val surface: Surface)

private val FLOOR = -TRAY_HEIGHT

private val PIECES = listOf(
    // 책상만 둔다. 카메라 뒤·장면 뒤까지 넓게 깔아, 화면 위쪽에는 책상 면이 멀어지며 이어지게 한다
    Piece(
        half = floatArrayOf(ROOM_HALF_SIZE, DESK_HALF_THICKNESS, ROOM_HALF_SIZE),
        center = floatArrayOf(0f, FLOOR - DESK_HALF_THICKNESS, 0f),
        surface = Surface.DESK,
    ),
)

/**
 * 트레이가 놓인 책상. 벽·창은 두지 않는다 (2026-12-01: 배경이 화면을 너무 많이 차지해 제거).
 * 그림자는 받기만 하고 드리우지 않는다.
 */
internal class RoomRig(private val stage: FilamentStage, material: Material) {
    private val engine: Engine = stage.engine
    private val entities = EntityManager.get()

    private val surfaces = mapOf(
        Surface.DESK to material.color(DESK_SRGB),
    )
    private val meshes = PIECES.map { boxMesh(engine, it.half[0], it.half[1], it.half[2]) }
    private val pieceEntities = IntArray(PIECES.size) { entities.create() }
    private val matrix = FloatArray(MATRIX_SIZE).also { it[0] = 1f; it[5] = 1f; it[10] = 1f; it[15] = 1f }

    init {
        PIECES.forEachIndexed { i, piece ->
            val entity = pieceEntities[i]
            val mesh = meshes[i]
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
                .material(0, surfaces.getValue(piece.surface))
                .castShadows(false)
                .receiveShadows(true)
                .build(engine, entity)
            val transforms = engine.transformManager
            transforms.create(entity)
            matrix[TX] = piece.center[0]
            matrix[TY] = piece.center[1]
            matrix[TZ] = piece.center[2]
            transforms.setTransform(transforms.getInstance(entity), matrix)
            stage.scene.addEntity(entity)
        }
    }

    fun destroy() {
        pieceEntities.forEach { entity ->
            stage.scene.removeEntity(entity)
            engine.destroyEntity(entity)
            entities.destroy(entity)
        }
        meshes.forEach { it.destroy(engine) }
        surfaces.values.forEach { engine.destroyMaterialInstance(it) }
    }

    private fun Material.color(srgb: FloatArray): MaterialInstance =
        createInstance().apply { setParameter("baseColor", Colors.RgbType.SRGB, srgb[0], srgb[1], srgb[2]) }
}
