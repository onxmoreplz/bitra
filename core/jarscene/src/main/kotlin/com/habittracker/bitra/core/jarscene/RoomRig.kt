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
private const val WALL_Z = -0.25f
private const val WALL_HALF_THICKNESS = 0.012f
private const val ROOM_HALF_SIZE = 2f
private const val DESK_HALF_THICKNESS = 0.01f
private const val HOLE_LEFT = -0.36f
private const val HOLE_RIGHT = 0.22f
private const val HOLE_BOTTOM = 0.05f
private const val HOLE_TOP = 0.85f
private const val FRAME_HALF_WIDTH = 0.011f
private const val FRAME_HALF_DEPTH = 0.012f
private const val MULLION_HALF_WIDTH = 0.0065f
private const val MULLION_X = -0.04f
private const val SILL_HALF_HEIGHT = 0.007f
private const val SILL_HALF_DEPTH = 0.03f
private const val SILL_OVERHANG = 0.03f
private const val CROSSBAR_Y = (HOLE_BOTTOM + HOLE_TOP) * 0.5f
private const val MATRIX_SIZE = 16
private const val TX = 12
private const val TY = 13
private const val TZ = 14
private const val HALF = 0.5f

// 참고 사진들의 공통 색: 꿀색 오크 책상, 따뜻한 베이지 벽, 짙은 갈색 나무 창틀
private val DESK_SRGB = floatArrayOf(0.80f, 0.62f, 0.42f)
private val WALL_SRGB = floatArrayOf(0.90f, 0.86f, 0.80f)
private val FRAME_SRGB = floatArrayOf(0.42f, 0.27f, 0.17f)

private enum class Surface { DESK, WALL, FRAME }

/** 상자 하나. half 는 반 길이, center 는 중심 (둘 다 x, y, z). */
private class Piece(val half: FloatArray, val center: FloatArray, val surface: Surface)

private val FLOOR = -TRAY_HEIGHT
private const val HOLE_CENTER_X = (HOLE_LEFT + HOLE_RIGHT) * HALF
private const val HOLE_HALF_WIDTH = (HOLE_RIGHT - HOLE_LEFT) * HALF
private const val HOLE_HALF_HEIGHT = (HOLE_TOP - HOLE_BOTTOM) * HALF
private const val WALL_CENTER_Z = WALL_Z - WALL_HALF_THICKNESS

private val PIECES = listOf(
    // 책상: 벽 앞에서 끝난다. 벽 너머까지 깔면 창 구멍으로 책상이 비쳐 풍경을 가린다
    Piece(
        half = floatArrayOf(ROOM_HALF_SIZE, DESK_HALF_THICKNESS, (ROOM_HALF_SIZE - WALL_Z) * HALF),
        center = floatArrayOf(0f, FLOOR - DESK_HALF_THICKNESS, (ROOM_HALF_SIZE + WALL_Z) * HALF),
        surface = Surface.DESK,
    ),
    // 벽: 창 구멍 왼쪽, 오른쪽, 아래, 위
    Piece(
        half = floatArrayOf((ROOM_HALF_SIZE + HOLE_LEFT) * HALF, ROOM_HALF_SIZE, WALL_HALF_THICKNESS),
        center = floatArrayOf((HOLE_LEFT - ROOM_HALF_SIZE) * HALF, FLOOR + ROOM_HALF_SIZE, WALL_CENTER_Z),
        surface = Surface.WALL,
    ),
    Piece(
        half = floatArrayOf((ROOM_HALF_SIZE - HOLE_RIGHT) * HALF, ROOM_HALF_SIZE, WALL_HALF_THICKNESS),
        center = floatArrayOf((HOLE_RIGHT + ROOM_HALF_SIZE) * HALF, FLOOR + ROOM_HALF_SIZE, WALL_CENTER_Z),
        surface = Surface.WALL,
    ),
    Piece(
        half = floatArrayOf(HOLE_HALF_WIDTH, (HOLE_BOTTOM - FLOOR) * HALF, WALL_HALF_THICKNESS),
        center = floatArrayOf(HOLE_CENTER_X, (HOLE_BOTTOM + FLOOR) * HALF, WALL_CENTER_Z),
        surface = Surface.WALL,
    ),
    Piece(
        half = floatArrayOf(HOLE_HALF_WIDTH, (FLOOR + 2 * ROOM_HALF_SIZE - HOLE_TOP) * HALF, WALL_HALF_THICKNESS),
        center = floatArrayOf(HOLE_CENTER_X, (FLOOR + 2 * ROOM_HALF_SIZE + HOLE_TOP) * HALF, WALL_CENTER_Z),
        surface = Surface.WALL,
    ),
    // 창틀: 양옆 기둥, 아래 가로대, 가운데 살, 창턱
    Piece(
        half = floatArrayOf(FRAME_HALF_WIDTH, HOLE_HALF_HEIGHT, FRAME_HALF_DEPTH),
        center = floatArrayOf(HOLE_LEFT, HOLE_BOTTOM + HOLE_HALF_HEIGHT, WALL_Z),
        surface = Surface.FRAME,
    ),
    Piece(
        half = floatArrayOf(FRAME_HALF_WIDTH, HOLE_HALF_HEIGHT, FRAME_HALF_DEPTH),
        center = floatArrayOf(HOLE_RIGHT, HOLE_BOTTOM + HOLE_HALF_HEIGHT, WALL_Z),
        surface = Surface.FRAME,
    ),
    Piece(
        half = floatArrayOf(HOLE_HALF_WIDTH + FRAME_HALF_WIDTH, FRAME_HALF_WIDTH, FRAME_HALF_DEPTH),
        center = floatArrayOf(HOLE_CENTER_X, HOLE_BOTTOM, WALL_Z),
        surface = Surface.FRAME,
    ),
    Piece(
        half = floatArrayOf(MULLION_HALF_WIDTH, HOLE_HALF_HEIGHT, FRAME_HALF_DEPTH),
        center = floatArrayOf(MULLION_X, HOLE_BOTTOM + HOLE_HALF_HEIGHT, WALL_Z),
        surface = Surface.FRAME,
    ),
    // 가로 살: 세로 살과 함께 창을 네 칸으로 나눈다
    Piece(
        half = floatArrayOf(HOLE_HALF_WIDTH, MULLION_HALF_WIDTH, FRAME_HALF_DEPTH),
        center = floatArrayOf(HOLE_CENTER_X, CROSSBAR_Y, WALL_Z),
        surface = Surface.FRAME,
    ),
    Piece(
        half = floatArrayOf(HOLE_HALF_WIDTH, MULLION_HALF_WIDTH, FRAME_HALF_DEPTH),
        center = floatArrayOf(HOLE_CENTER_X, HOLE_TOP, WALL_Z),
        surface = Surface.FRAME,
    ),
    Piece(
        half = floatArrayOf(HOLE_HALF_WIDTH + SILL_OVERHANG, SILL_HALF_HEIGHT, SILL_HALF_DEPTH),
        center = floatArrayOf(HOLE_CENTER_X, HOLE_BOTTOM, WALL_Z + WALL_HALF_THICKNESS),
        surface = Surface.FRAME,
    ),
)

/**
 * 트레이가 놓인 방: 책상, 창이 뚫린 벽, 창틀.
 *
 * 창 구멍 너머에는 아무것도 그리지 않는다. 화면이 투명하게 지워지므로 그 자리에는
 * 장면 뒤에 Compose가 그린 풍경 사진([drawWindowView])이 보인다. 풍경을 3D로 두지 않는 이유는
 * 카메라가 27° 내려다봐서 3D 풍경이면 창으로 들판 한 줄만 보이고 하늘·언덕이 안 보이기 때문이다.
 *
 * 그림자는 받기만 하고 드리우지 않는다. 그림자 지도가 구슬·트레이만 감싸야 그림자가 선명하다.
 */
internal class RoomRig(private val stage: FilamentStage, material: Material) {
    private val engine: Engine = stage.engine
    private val entities = EntityManager.get()

    private val surfaces = mapOf(
        Surface.DESK to material.color(DESK_SRGB),
        Surface.WALL to material.color(WALL_SRGB),
        Surface.FRAME to material.color(FRAME_SRGB),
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
