package com.habittracker.bitra.core.jarscene

import android.content.res.AssetManager
import com.habittracker.bitra.core.model.BeadColor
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

private const val MATRIX_SIZE = 16
private const val SH_BANDS = 3
private const val TX = 12
private const val TY = 13
private const val TZ = 14

private const val SUN_LUX = 90_000f
private const val SUN_ANGULAR_RADIUS = 1.5f

/**
 * 반사·확산광 환경: Poly Haven "Lebombo"(CC0) 실내 HDRI, 흰 벽과 큰 창이 있는 거실.
 * 창이 병 뒤 약간 왼쪽에 오도록 돌린 뒤 cmgen으로 굽는다 (커밋 메시지에 절차).
 * 값은 HDR의 복사휘도에 곱하는 배율이다. 화면 노출(f/16, 1/125s, ISO 100)에 맞춰 잡았고 실기기에서 조정한다.
 */
private const val IBL_PATH = "ibl/room_ibl.ktx"
private const val IBL_INTENSITY = 40_000f
private const val VARIANT_STRIDE = 3
private const val VARIANT_ROUGHNESS_STEP = 0.05f
private val WoodTones = listOf(
    floatArrayOf(0.84f, 0.72f, 0.58f),
    floatArrayOf(0.78f, 0.60f, 0.45f),
    floatArrayOf(0.73f, 0.48f, 0.35f),
    floatArrayOf(0.88f, 0.76f, 0.62f),
)
private val WhiteTones = listOf(
    floatArrayOf(0.96f, 0.95f, 0.93f),
    floatArrayOf(0.93f, 0.91f, 0.87f),
    floatArrayOf(0.86f, 0.85f, 0.84f),
    floatArrayOf(0.95f, 0.94f, 0.92f),
)
private const val APERTURE = 16f
private const val SHUTTER = 1f / 125f
private const val ISO = 100f

private val SUN_COLOR_SRGB = floatArrayOf(1f, 0.96f, 0.9f)
/** 창으로 들어오는 햇빛: 병 뒤(-z) 위쪽에서 카메라 쪽(+z)으로. 그림자가 앞으로 떨어지는 역광 제품 사진 구도. */
private val SUN_DIRECTION = floatArrayOf(0.2f, -0.45f, 0.87f)

// 무광(매트) 본체: 거칠기를 높여 날카로운 하이라이트를 없앤다 (2026-12-01 시안 결정). 위의 얇은 광택층은 bead.mat 에서 더한다 (2026-12-03)
private const val MATTE_ROUGHNESS = 0.85f
private const val GLASS_ALPHA = 0.10f
private const val GLASS_ROUGHNESS = 0.02f

/**
 * 유리 윤곽 강조. 면이 시선과 비스듬할수록 이 색에 가깝게(덜 투명하게) 칠한다.
 * 지수가 클수록 윤곽 쪽에만 좁게 걸린다. 두꺼운 유리 단면처럼 살짝 푸른 흰색이다.
 */
private const val GLASS_EDGE_ALPHA = 0.5f
private const val GLASS_EDGE_POWER = 2.2f

/** 병 입구 테두리. 유리 두께의 단면이라 실제 유리잔에서도 가장 밝게 보이는 선이다. */
private const val LIP_ALPHA = 0.9f

/** 유리 두께 (m). 보이는 유리 면을 물리 충돌 경계(안쪽 면)보다 이만큼 바깥에 그린다. */
private const val GLASS_THICKNESS = 0.001f

/**
 * 카메라: 시안의 3/4 구도. 정면에서 오른쪽으로 약 22°(yaw), 위에서 약 27°(pitch) 내려다본다.
 * 단위 m. 바라보는 점은 병 위쪽 허공이라 병이 화면 아래쪽에 놓이고, 위쪽에 창이 들어온다.
 */
private const val CAMERA_YAW = 0.38
private const val CAMERA_PITCH = 0.48
private const val CAMERA_DISTANCE = 0.64
private val TARGET = doubleArrayOf(0.0, 0.115, 0.0)

/**
 * 구슬 병 장면: 조명, 유리병 (배경은 화면 바탕색이 비친다), 구슬 [BeadWorld.capacity]개. 구슬 색은 [paint]를 따른다.
 *
 * - 구슬 엔티티는 처음에 용량만큼 만들어 두고, 담긴 수만큼만 장면에 넣고 뺀다 (프레임 중 생성/파괴 없음).
 * - 매 프레임 물리 위치를 TransformManager에 반영한다. 행렬 배열 하나를 재사용한다.
 * - 구슬 메시와 재질 인스턴스(원목색/흰색 변형)는 모든 구슬이 공유한다.
 */
internal class JarSceneRenderer(
    private val stage: FilamentStage,
    assets: AssetManager,
    private val simulation: JarSimulation,
    private val paint: BeadPaint,
) {
    private val engine: Engine = stage.engine
    private val entities = EntityManager.get()

    private val beadMaterial = loadMaterial(engine, assets, "materials/bead.filamat")
    private val glassMaterial = loadMaterial(engine, assets, "materials/glass.filamat")
    private val lipMaterial = loadMaterial(engine, assets, "materials/lip.filamat")
    private val shadowMaterial = loadMaterial(engine, assets, "materials/shadow.filamat")
    // 도자기 구슬처럼 보이도록 색조·거칠기가 조금씩 다른 변형을 색마다 둔다 (구슬마다 하나를 고른다).
    // 원목색은 베이지에서 테라코타까지, 흰색은 흰색에서 옅은 회색까지만 흩어 두 색이 서로 헷갈리지 않게 한다
    private val woodBeads = beadTones(WoodTones)
    private val whiteBeads = beadTones(WhiteTones)
    private val glass = glassMaterial.createInstance().apply {
        setParameter("tint", Colors.RgbaType.SRGB, 0.88f, 0.95f, 0.95f, GLASS_ALPHA)
        setParameter("roughness", GLASS_ROUGHNESS)
        setParameter("edge", Colors.RgbaType.SRGB, 0.92f, 0.98f, 1f, GLASS_EDGE_ALPHA)
        setParameter("edgePower", GLASS_EDGE_POWER)
    }
    private fun beadTones(tones: List<FloatArray>): List<MaterialInstance> =
        tones.mapIndexed { index, rgb ->
            beadMaterial.createInstance().apply {
                setParameter("baseColor", Colors.RgbType.SRGB, rgb[0], rgb[1], rgb[2])
                setParameter("roughness", MATTE_ROUGHNESS + VARIANT_ROUGHNESS_STEP * (index - 1))
            }
        }
    private val lip = lipMaterial.createInstance().apply {
        setParameter("color", Colors.RgbaType.SRGB, 1f, 1f, 1f, LIP_ALPHA)
    }

    private val beadMesh = sphereMesh(engine, simulation.world.beadRadius)
    private val jarMesh = latheMesh(engine, simulation.world.jar, outset = GLASS_THICKNESS)
    private val lipMesh = simulation.world.jar.let { jar ->
        val inner = jar.innerRadiusAt(jar.height)
        annulusMesh(engine, inner, inner + GLASS_THICKNESS)
    }

    private val sun = entities.create()
    private val ibl = loadIbl(engine, assets, IBL_PATH)
    private val indirectLight = IndirectLight.Builder()
        .reflections(ibl.reflections)
        .irradiance(SH_BANDS, ibl.sphericalHarmonics)
        .intensity(IBL_INTENSITY)
        .build(engine)
    private val jarEntity = entities.create()
    private val lipEntity = entities.create()
    private val contactShadow = ContactShadow(stage, shadowMaterial, sceneShadows())
    private val lid = JarLid(stage, beadMaterial, simulation.world.jar)
    private val beadEntities = IntArray(simulation.world.capacity) { entities.create() }

    private val matrix = FloatArray(MATRIX_SIZE).also { it[0] = 1f; it[5] = 1f; it[10] = 1f; it[15] = 1f }
    private var beadsInScene = 0
    private var lastFrame = -1L
    // 구슬마다 지금 칠해 둔 색. 바뀐 구슬만 재질을 바꿔 끼운다
    private val paintedColors = arrayOfNulls<BeadColor>(beadEntities.size)
    private var paintedVersion = -1

    init {
        setUpCamera()
        setUpLights()
        addRenderable(jarEntity, jarMesh, glass, castShadows = false)
        addRenderable(lipEntity, lipMesh, lip, castShadows = false)
        engine.transformManager.create(lipEntity)
        matrix[TY] = simulation.world.jar.height
        engine.transformManager.setTransform(engine.transformManager.getInstance(lipEntity), matrix)
        beadEntities.forEachIndexed { i, entity ->
            val color = paint.colorAt(i)
            buildRenderable(entity, beadMesh, beadMaterialFor(i, color), castShadows = true)
            paintedColors[i] = color
            engine.transformManager.create(entity)
        }
        paintedVersion = paint.version
        stage.needsRender = ::sync
    }

    /** 구슬 [index] 에 [color] 를 칠할 재질. 같은 색 안에서도 구슬마다 변형을 돌려 쓴다. */
    private fun beadMaterialFor(index: Int, color: BeadColor): MaterialInstance {
        val variants = when (color) {
            BeadColor.WOOD -> woodBeads
            BeadColor.WHITE -> whiteBeads
        }
        return variants[index * VARIANT_STRIDE % variants.size]
    }

    /** 색이 바뀐 구슬만 재질을 바꿔 끼운다. 바꾼 게 있으면 true. */
    private fun repaint(): Boolean {
        if (paint.version == paintedVersion) return false
        paintedVersion = paint.version
        val renderables = engine.renderableManager
        var changed = false
        beadEntities.forEachIndexed { i, entity ->
            val color = paint.colorAt(i)
            if (paintedColors[i] != color) {
                renderables.setMaterialInstanceAt(renderables.getInstance(entity), 0, beadMaterialFor(i, color))
                paintedColors[i] = color
                changed = true
            }
        }
        return changed
    }

    /** 시뮬레이션이 새 프레임을 냈거나 구슬 색이 바뀌었으면 반영하고 true. */
    private fun sync(): Boolean {
        val repainted = repaint()
        val frame = simulation.frame
        if (frame == lastFrame) return repainted
        lastFrame = frame
        val world = simulation.world
        showBeads(world.beadCount)
        lid.show(simulation.lidShown)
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
            // 그림자는 끈다: 구슬이 움직일 때마다 그림자 맵이 다시 맞춰져 흔들리고, 비용 대비 보이는 게 없다
            .castShadows(false)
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
        contactShadow.destroy()
        lid.destroy()
        (beadEntities + jarEntity + lipEntity + sun).forEach { entity ->
            stage.scene.removeEntity(entity)
            engine.destroyEntity(entity)
            entities.destroy(entity)
        }
        engine.destroyIndirectLight(indirectLight)
        engine.destroyTexture(ibl.reflections)
        listOf(beadMesh, jarMesh, lipMesh).forEach { it.destroy(engine) }
        (woodBeads + whiteBeads + listOf(glass, lip)).forEach { engine.destroyMaterialInstance(it) }
        listOf(beadMaterial, glassMaterial, lipMaterial, shadowMaterial)
            .forEach { engine.destroyMaterial(it) }
    }
}

/** assets 의 컴파일된 재질(.filamat, matc 1.74 / material version 74)을 읽는다. 엔진 버전과 정확히 일치해야 한다. */
private fun loadMaterial(engine: Engine, assets: AssetManager, path: String): Material {
    val bytes = assets.open(path).use { it.readBytes() }
    val buffer: Buffer = ByteBuffer.allocateDirect(bytes.size).put(bytes)
    return Material.Builder().payload(buffer.flip(), bytes.size).build(engine)
}
