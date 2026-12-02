package com.habittracker.bitra.core.jarscene

import com.google.android.filament.Box
import com.google.android.filament.Engine
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt
import kotlin.math.sin

private const val XYZ = 3
private const val HALF = 0.5f
private const val ROD_SEGMENTS = 20
private const val DISC_SEGMENTS = 64
private const val RING_VERTICES = 2
private const val INDICES_PER_QUAD = 6
private const val FLAT_HALF_HEIGHT = 1e-4f
private const val GRID = 6

/** 사각형 하나를 삼각형 두 개로: 꼭짓점 0-1-2, 0-2-3 (반시계). */
private val QUAD_TRIANGLES = intArrayOf(0, 1, 2, 0, 2, 3)

/** (법선, u, v) 9개 값: u × v = 법선 이 되도록 골라 바깥에서 볼 때 반시계 방향이 되게 한다. */
private val BOX_FACES = listOf(
    floatArrayOf(1f, 0f, 0f, 0f, 0f, -1f, 0f, 1f, 0f),
    floatArrayOf(-1f, 0f, 0f, 0f, 0f, 1f, 0f, 1f, 0f),
    floatArrayOf(0f, 1f, 0f, 0f, 0f, 1f, 1f, 0f, 0f),
    floatArrayOf(0f, -1f, 0f, 1f, 0f, 0f, 0f, 0f, 1f),
    floatArrayOf(0f, 0f, 1f, 1f, 0f, 0f, 0f, 1f, 0f),
    floatArrayOf(0f, 0f, -1f, 0f, 1f, 0f, 1f, 0f, 0f),
)

// 트레이와 슬롯 막대에 쓰는 메시. 병·구슬 메시는 FilamentMeshes.kt 에 있다.

/**
 * 원점 중심의 직육면체. 면마다 정점을 따로 둬서 모서리가 각지게 보이게 한다.
 *
 * [texture] 를 주면 UV를 만든다: 텍스처 한 장이 가로 [BoxTexture.width] m, 세로 [BoxTexture.height] m 를 덮는다.
 * 텍스처의 가로(나뭇결 방향)는 윗면·앞뒷면에서 x축, 옆면에서 z축을 따른다.
 */
internal fun boxMesh(engine: Engine, halfX: Float, halfY: Float, halfZ: Float, texture: BoxTexture? = null): Mesh {
    val positions = ArrayList<Float>()
    val normals = ArrayList<Float>()
    val indices = ArrayList<Short>()
    val uvs = ArrayList<Float>()
    // (법선, u, v): u × v = 법선 이 되도록 골라 바깥에서 볼 때 반시계 방향이 되게 한다
    val half = floatArrayOf(halfX, halfY, halfZ)
    for (face in BOX_FACES) {
        val base = (positions.size / XYZ).toShort()
        for ((su, sv) in listOf(-1f to -1f, 1f to -1f, 1f to 1f, -1f to 1f)) {
            val corner = FloatArray(XYZ)
            for (axis in 0 until XYZ) {
                val p = face[axis] + su * face[XYZ + axis] + sv * face[2 * XYZ + axis]
                corner[axis] = p * half[axis]
                positions += corner[axis]
                normals += face[axis]
            }
            if (texture != null) uvs += texture.uvAt(corner, face)
        }
        for (k in QUAD_TRIANGLES) indices += (base + k).toShort()
    }
    val box = Box(0f, 0f, 0f, halfX, halfY, halfZ)
    val uvArray = if (texture != null) uvs.toFloatArray() else null
    val data = MeshData(positions.toFloatArray(), normals.toFloatArray(), indices.toShortArray(), uvArray)
    return buildMesh(engine, data, box)
}

/** 한 축의 격자 좌표: 모서리 둥근 영역(반지름 [r])에 점을 더 촘촘히 둔다. 오름차순이고 0을 중심으로 대칭이다. */
private fun roundedGrid(half: Float, r: Float): FloatArray {
    val edge = floatArrayOf(-half, -half + r * HALF, -half + r)
    return floatArrayOf(edge[0], edge[1], edge[2], -edge[2], -edge[1], -edge[0])
}

/**
 * 모서리를 둥글게 깎은 직육면체 (원점 중심). 모서리가 빛을 받아 반짝여서 각진 상자보다 실물처럼 보인다.
 *
 * 면마다 격자를 만들고, 모서리 가까운 점은 안쪽 상자([bevel] 만큼 줄인 상자)에서 바깥으로 [bevel] 만큼 밀어
 * 둥근 단면과 부드러운 법선을 얻는다. [texture] 는 [boxMesh] 와 같다.
 */
internal fun roundedBoxMesh(
    engine: Engine,
    halfX: Float,
    halfY: Float,
    halfZ: Float,
    bevel: Float,
    texture: BoxTexture? = null,
): Mesh {
    val half = floatArrayOf(halfX, halfY, halfZ)
    val grids = Array(XYZ) { roundedGrid(half[it], bevel) }
    val positions = ArrayList<Float>()
    val normals = ArrayList<Float>()
    val uvs = ArrayList<Float>()
    val indices = ArrayList<Short>()
    for (face in BOX_FACES) {
        val base = (positions.size / XYZ).toShort()
        val axis = (0 until XYZ).first { face[it] != 0f }
        val uAxis = (0 until XYZ).first { face[XYZ + it] != 0f }
        val vAxis = (0 until XYZ).first { face[2 * XYZ + it] != 0f }
        for (j in 0 until GRID) {
            for (i in 0 until GRID) {
                val p = FloatArray(XYZ)
                p[axis] = face[axis] * half[axis]
                p[uAxis] = face[XYZ + uAxis] * grids[uAxis][i]
                p[vAxis] = face[2 * XYZ + vAxis] * grids[vAxis][j]
                val n = FloatArray(XYZ)
                val q = FloatArray(XYZ)
                var len = 0f
                for (k in 0 until XYZ) {
                    val inner = max(-(half[k] - bevel), min(half[k] - bevel, p[k]))
                    n[k] = p[k] - inner
                    len += n[k] * n[k]
                }
                len = sqrt(len)
                for (k in 0 until XYZ) {
                    val inner = p[k] - n[k]
                    n[k] /= len
                    q[k] = inner + n[k] * bevel
                }
                positions += q.toList()
                normals += n.toList()
                if (texture != null) uvs += texture.uvAt(q, face)
            }
        }
        for (j in 0 until GRID - 1) {
            for (i in 0 until GRID - 1) {
                val a = base + j * GRID + i
                val b = a + 1
                val c = a + GRID + 1
                val d = a + GRID
                for (k in intArrayOf(a, b, c, a, c, d)) indices += k.toShort()
            }
        }
    }
    val uvArray = if (texture != null) uvs.toFloatArray() else null
    val data = MeshData(positions.toFloatArray(), normals.toFloatArray(), indices.toShortArray(), uvArray)
    return buildMesh(engine, data, Box(0f, 0f, 0f, halfX, halfY, halfZ))
}

/** 상자에 입힐 텍스처 한 장이 덮는 실제 크기 (m). */
internal class BoxTexture(val width: Float, val height: Float) {
    /** 면 법선 방향에 따라 꼭짓점 위치를 두 축으로 투영한다 (윗면 x·z, 앞뒷면 x·y, 옆면 z·y). */
    fun uvAt(corner: FloatArray, face: FloatArray): List<Float> {
        val (u, v) = when {
            face[1] != 0f -> corner[0] to corner[2]
            face[2] != 0f -> corner[0] to corner[1]
            else -> corner[2] to corner[1]
        }
        return listOf(u / width, v / height)
    }
}

/** x축으로 누운 원기둥(양 끝 막음). 원점 중심. 트레이 슬롯의 나무 막대. */
internal fun rodMesh(engine: Engine, radius: Float, length: Float): Mesh {
    val positions = ArrayList<Float>()
    val normals = ArrayList<Float>()
    val indices = ArrayList<Short>()
    val halfLength = length * HALF
    for (end in listOf(-halfLength, halfLength)) {
        for (segment in 0..ROD_SEGMENTS) {
            val theta = 2f * Math.PI.toFloat() * segment / ROD_SEGMENTS
            positions += listOf(end, radius * cos(theta), radius * sin(theta))
            normals += listOf(0f, cos(theta), sin(theta))
        }
    }
    val stride = ROD_SEGMENTS + 1
    for (segment in 0 until ROD_SEGMENTS) {
        val a = segment
        val b = segment + 1
        val c = segment + stride
        val d = segment + 1 + stride
        for (k in intArrayOf(a, b, c, b, d, c)) indices += k.toShort()
    }
    for ((end, sign) in listOf(-halfLength to -1f, halfLength to 1f)) {
        val center = (positions.size / XYZ).toShort()
        positions += listOf(end, 0f, 0f)
        normals += listOf(sign, 0f, 0f)
        val first = positions.size / XYZ
        for (segment in 0..ROD_SEGMENTS) {
            val theta = 2f * Math.PI.toFloat() * segment / ROD_SEGMENTS
            positions += listOf(end, radius * cos(theta), radius * sin(theta))
            normals += listOf(sign, 0f, 0f)
        }
        for (segment in 0 until ROD_SEGMENTS) {
            val p = (first + segment).toShort()
            val q = (first + segment + 1).toShort()
            if (sign > 0f) indices += listOf(center, p, q) else indices += listOf(center, q, p)
        }
    }
    val box = Box(0f, 0f, 0f, halfLength, radius, radius)
    return buildMesh(engine, MeshData(positions.toFloatArray(), normals.toFloatArray(), indices.toShortArray()), box)
}

/** y = 0 평면의 고리(위쪽 법선). 병이 놓이는 자리에 파인 홈. */
internal fun annulusMesh(engine: Engine, innerRadius: Float, outerRadius: Float): Mesh {
    val positions = ArrayList<Float>()
    val normals = ArrayList<Float>()
    for (segment in 0..DISC_SEGMENTS) {
        val theta = 2f * Math.PI.toFloat() * segment / DISC_SEGMENTS
        for (radius in listOf(innerRadius, outerRadius)) {
            positions += listOf(radius * cos(theta), 0f, radius * sin(theta))
            normals += listOf(0f, 1f, 0f)
        }
    }
    val indices = ShortArray(DISC_SEGMENTS * INDICES_PER_QUAD)
    var k = 0
    for (segment in 0 until DISC_SEGMENTS) {
        val inner = segment * RING_VERTICES
        val outer = inner + 1
        val nextInner = inner + RING_VERTICES
        val nextOuter = nextInner + 1
        for (index in intArrayOf(inner, nextInner, outer, outer, nextInner, nextOuter)) indices[k++] = index.toShort()
    }
    val box = Box(0f, 0f, 0f, outerRadius, FLAT_HALF_HEIGHT, outerRadius)
    return buildMesh(engine, MeshData(positions.toFloatArray(), normals.toFloatArray(), indices), box)
}
