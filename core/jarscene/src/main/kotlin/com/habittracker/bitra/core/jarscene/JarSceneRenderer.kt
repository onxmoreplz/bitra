package com.habittracker.bitra.core.jarscene

import android.content.res.AssetManager
import com.habittracker.bitra.core.model.BeadColor
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.physics.BeadWorld
import com.google.android.filament.Colors
import com.google.android.filament.Engine
import com.google.android.filament.EntityManager
import com.google.android.filament.IndirectLight
import com.google.android.filament.LightManager
import com.google.android.filament.Material
import com.google.android.filament.MaterialInstance
import com.google.android.filament.RenderableManager
import java.nio.Buffer
import java.nio.ByteBuffer
import kotlin.math.cos
import kotlin.math.sin

// 화면 밖까지 이어지도록 넓게 깐다 (가장자리가 보이면 바닥이 떠 보인다)
private const val GROUND_RADIUS = 3f
private const val MATRIX_SIZE = 16
private const val TX = 12
private const val TY = 13
private const val TZ = 14

private const val SUN_LUX = 90_000f
private const val SUN_ANGULAR_RADIUS = 1.5f
private const val AMBIENT_LUX = 25_000f
private const val APERTURE = 16f
private const val SHUTTER = 1f / 125f
private const val ISO = 100f

private val SUN_COLOR_SRGB = floatArrayOf(1f, 0.96f, 0.9f)
private val SUN_DIRECTION = floatArrayOf(-0.45f, -1f, -0.35f)

// 무광(매트) 구슬: 거칠기를 높여 반짝이는 하이라이트를 없앤다 (2026-12-01 시안 결정)
private const val MATTE_ROUGHNESS = 0.85f
private const val GLASS_ALPHA = 0.16f
private const val GLASS_ROUGHNESS = 0.06f

/** 유리 두께 (m). 보이는 유리 면을 물리 충돌 경계(안쪽 면)보다 이만큼 바깥에 그린다. */
private const val GLASS_THICKNESS = 0.0015f

/**
 * 카메라: 시안의 3/4 구도. 정면에서 오른쪽으로 약 22°(yaw), 위에서 약 27°(pitch) 내려다본다.
 * 단위 m. 바라보는 점은 병과 슬롯 사이, 병 높이의 중간쯤이다.
 */
private const val CAMERA_YAW = 0.38
private const val CAMERA_PITCH = 0.48
private const val CAMERA_DISTANCE = 0.46
private val TARGET = doubleArrayOf(0.027, 0.022, 0.0)

/**
 * 구슬 병 장면: 조명, 유리병, 바닥, 구슬 [BeadWorld.capacity]개. 구슬 색은 [beadStyle]을 따른다.
 *
 * - 구슬 엔티티는 처음에 용량만큼 만들어 두고, 담긴 수만큼만 장면에 넣고 뺀다 (프레임 중 생성/파괴 없음).
 * - 매 프레임 물리 위치를 TransformManager에 반영한다. 행렬 배열 하나를 재사용한다.
 * - 구슬 메시와 재질 인스턴스(검정/흰색 2개)는 모든 구슬이 공유한다.
 */
internal class JarSceneRenderer(
    private val stage: FilamentStage,
    assets: AssetManager,
    private val simulation: JarSimulation,
    private val beadStyle: BeadStyle,
) {
    private val engine: Engine = stage.engine
    private val entities = EntityManager.get()

    private val beadMaterial = loadMaterial(engine, assets, "materials/bead.filamat")
    private val glassMaterial = loadMaterial(engine, assets, "materials/glass.filamat")
    private val groundMaterial = loadMaterial(engine, assets, "materials/ground.filamat")
    private val blackBead = beadMaterial.createInstance().apply {
        setParameter("baseColor", Colors.RgbType.SRGB, 0.05f, 0.05f, 0.055f)
        setParameter("roughness", MATTE_ROUGHNESS)
    }
    private val whiteBead = beadMaterial.createInstance().apply {
        setParameter("baseColor", Colors.RgbType.SRGB, 0.90f, 0.89f, 0.86f)
        setParameter("roughness", MATTE_ROUGHNESS)
    }
    private val glass = glassMaterial.createInstance().apply {
        setParameter("tint", Colors.RgbaType.SRGB, 0.93f, 0.96f, 0.98f, GLASS_ALPHA)
        setParameter("roughness", GLASS_ROUGHNESS)
    }
    private val ground = groundMaterial.createInstance().apply {
        // 흰 화면 배경과 이어지도록 거의 흰 바닥. 그림자만 보이게 한다
        setParameter("baseColor", Colors.RgbType.SRGB, 0.93f, 0.92f, 0.90f)
    }

    private val beadMesh = sphereMesh(engine, simulation.world.beadRadius)
    private val jarMesh = latheMesh(engine, simulation.world.jar, outset = GLASS_THICKNESS)
    private val groundMesh = discMesh(engine, GROUND_RADIUS)

    private val sun = entities.create()
    private val indirectLight = IndirectLight.Builder()
        .irradiance(1, floatArrayOf(0.62f, 0.64f, 0.74f))
        .intensity(AMBIENT_LUX)
        .build(engine)
    private val jarEntity = entities.create()
    private val groundEntity = entities.create()
    private val tray = TrayRig(stage, groundMaterial)
    private val beadEntities = IntArray(simulation.world.capacity) { entities.create() }

    private val matrix = FloatArray(MATRIX_SIZE).also { it[0] = 1f; it[5] = 1f; it[10] = 1f; it[15] = 1f }
    private var beadsInScene = 0
    private var lastFrame = -1L

    init {
        setUpCamera()
        setUpLights()
        addRenderable(groundEntity, groundMesh, ground, castShadows = false)
        // 바닥은 트레이 밑면 높이에 둔다 (트레이 윗면이 y = 0)
        engine.transformManager.create(groundEntity)
        matrix[TY] = -TRAY_HEIGHT
        engine.transformManager.setTransform(engine.transformManager.getInstance(groundEntity), matrix)
        addRenderable(jarEntity, jarMesh, glass, castShadows = false)
        beadEntities.forEachIndexed { i, entity ->
            val material = when (beadStyle.colorAt(i)) {
                BeadColor.BLACK -> blackBead
                BeadColor.WHITE -> whiteBead
            }
            buildRenderable(entity, beadMesh, material, castShadows = true)
            engine.transformManager.create(entity)
        }
        stage.needsRender = ::sync
    }

    /** 시뮬레이션이 새 프레임을 냈으면 구슬 위치를 반영하고 true. */
    private fun sync(): Boolean {
        val frame = simulation.frame
        if (frame == lastFrame) return false
        lastFrame = frame
        val world = simulation.world
        showBeads(world.beadCount)
        tray.showRods(simulation.filledSlots)
        val positions = simulation.positions
        world.copyPositionsInto(positions)
        val transforms = engine.transformManager
        for (i in 0 until world.beadCount) {
            matrix[TX] = positions[i * BeadWorld.AXES]
            matrix[TY] = positions[i * BeadWorld.AXES + 1]
            matrix[TZ] = positions[i * BeadWorld.AXES + 2]
            transforms.setTransform(transforms.getInstance(beadEntities[i]), matrix)
        }
        return true
    }

    /** 장면에 있는 구슬 수를 [count]에 맞춘다 (담기면 추가, 되돌리기·리셋이면 제거). */
    private fun showBeads(count: Int) {
        while (beadsInScene < count) stage.scene.addEntity(beadEntities[beadsInScene++])
        while (beadsInScene > count) stage.scene.removeEntity(beadEntities[--beadsInScene])
    }

    private fun setUpCamera() {
        stage.camera.setExposure(APERTURE, SHUTTER, ISO)
        val horizontal = CAMERA_DISTANCE * cos(CAMERA_PITCH)
        val eyeX = TARGET[0] + horizontal * sin(CAMERA_YAW)
        val eyeY = TARGET[1] + CAMERA_DISTANCE * sin(CAMERA_PITCH)
        val eyeZ = TARGET[2] + horizontal * cos(CAMERA_YAW)
        stage.camera.lookAt(eyeX, eyeY, eyeZ, TARGET[0], TARGET[1], TARGET[2], 0.0, 1.0, 0.0)
    }

    private fun setUpLights() {
        val sunColor = Colors.toLinear(Colors.RgbType.SRGB, SUN_COLOR_SRGB)
        LightManager.Builder(LightManager.Type.SUN)
            .color(sunColor[0], sunColor[1], sunColor[2])
            .intensity(SUN_LUX)
            .direction(SUN_DIRECTION[0], SUN_DIRECTION[1], SUN_DIRECTION[2])
            .sunAngularRadius(SUN_ANGULAR_RADIUS)
            .castShadows(true)
            .build(engine, sun)
        stage.scene.addEntity(sun)
        stage.scene.setIndirectLight(indirectLight)
    }

    private fun addRenderable(entity: Int, mesh: Mesh, material: MaterialInstance, castShadows: Boolean) {
        buildRenderable(entity, mesh, material, castShadows)
        stage.scene.addEntity(entity)
    }

    private fun buildRenderable(entity: Int, mesh: Mesh, material: MaterialInstance, castShadows: Boolean) {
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

    /** [FilamentStage.destroy] 전에 호출한다. 엔진이 만든 것은 엔진으로, 엔티티는 EntityManager로 정리한다. */
    fun destroy() {
        stage.needsRender = { false }
        tray.destroy()
        (beadEntities + jarEntity + groundEntity + sun).forEach { entity ->
            stage.scene.removeEntity(entity)
            engine.destroyEntity(entity)
            entities.destroy(entity)
        }
        engine.destroyIndirectLight(indirectLight)
        listOf(beadMesh, jarMesh, groundMesh).forEach { it.destroy(engine) }
        listOf(blackBead, whiteBead, glass, ground).forEach { engine.destroyMaterialInstance(it) }
        listOf(beadMaterial, glassMaterial, groundMaterial).forEach { engine.destroyMaterial(it) }
    }
}

/** assets 의 컴파일된 재질(.filamat, matc 1.74 / material version 74)을 읽는다. 엔진 버전과 정확히 일치해야 한다. */
private fun loadMaterial(engine: Engine, assets: AssetManager, path: String): Material {
    val bytes = assets.open(path).use { it.readBytes() }
    val buffer: Buffer = ByteBuffer.allocateDirect(bytes.size).put(bytes)
    return Material.Builder().payload(buffer.flip(), bytes.size).build(engine)
}
