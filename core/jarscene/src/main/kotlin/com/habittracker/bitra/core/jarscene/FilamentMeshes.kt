package com.habittracker.bitra.core.jarscene

import com.habittracker.bitra.core.physics.JarShape
import com.google.android.filament.Box
import com.google.android.filament.Engine
import com.google.android.filament.IndexBuffer
import com.google.android.filament.VertexBuffer
import java.nio.Buffer
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

private const val FLOAT_BYTES = 4
private const val SHORT_BYTES = 2
private const val XYZ = 3
private const val QUAT = 4
private const val UV = 2
private const val UV_BUFFER = 2
private const val SPHERE_RINGS = 20
private const val SPHERE_SEGMENTS = 32
private const val LATHE_SAMPLES = 48
private const val LATHE_SEGMENTS = 64
private const val SLOPE_DELTA = 1e-4f
private const val POLE_THRESHOLD = 0.99f
private const val HALF = 0.5f
private const val INDICES_PER_QUAD = 6

/** GPU에 올린 메시 하나 (정점 버퍼 + 인덱스 버퍼). */
internal class Mesh(
    val vertexBuffer: VertexBuffer,
    val indexBuffer: IndexBuffer,
    val indexCount: Int,
    val boundingBox: Box,
) {
    fun destroy(engine: Engine) {
        engine.destroyVertexBuffer(vertexBuffer)
        engine.destroyIndexBuffer(indexBuffer)
    }
}

/** 구슬: 원점 중심의 UV 구. 위치를 정규화한 것이 곧 법선이다. */
internal fun sphereMesh(engine: Engine, radius: Float): Mesh {
    val positions = ArrayList<Float>()
    val normals = ArrayList<Float>()
    for (ring in 0..SPHERE_RINGS) {
        val phi = Math.PI.toFloat() * ring / SPHERE_RINGS
        for (segment in 0..SPHERE_SEGMENTS) {
            val theta = 2f * Math.PI.toFloat() * segment / SPHERE_SEGMENTS
            val nx = sin(phi) * cos(theta)
            val ny = cos(phi)
            val nz = sin(phi) * sin(theta)
            normals += listOf(nx, ny, nz)
            positions += listOf(nx * radius, ny * radius, nz * radius)
        }
    }
    val indices = gridIndices(SPHERE_RINGS, SPHERE_SEGMENTS)
    val box = Box(0f, 0f, 0f, radius, radius, radius)
    return buildMesh(engine, MeshData(positions.toFloatArray(), normals.toFloatArray(), indices), box)
}

/**
 * 유리병: [JarShape] 프로파일을 세로축으로 회전시킨 곡면 (선반 가공, lathe).
 * 물리 엔진이 쓰는 바로 그 프로파일을 [outset] 만큼 바깥으로 민다. 충돌 경계는 유리 안쪽 면이고,
 * 보이는 면은 유리 두께만큼 바깥이어야 벽에 닿은 구슬이 병 윤곽 밖으로 삐져나와 보이지 않는다.
 * 법선은 반지름 방향에 프로파일 기울기를 반영한다: (cosθ, -dr/dy, sinθ).
 */
internal fun latheMesh(engine: Engine, jar: JarShape, outset: Float = 0f): Mesh {
    val positions = ArrayList<Float>()
    val normals = ArrayList<Float>()
    var maxRadius = 0f
    for (sample in 0..LATHE_SAMPLES) {
        val y = jar.height * sample / LATHE_SAMPLES
        val radius = jar.innerRadiusAt(y) + outset
        maxRadius = maxOf(maxRadius, radius)
        val slope = (jar.innerRadiusAt(y + SLOPE_DELTA) - jar.innerRadiusAt(y - SLOPE_DELTA)) / (2f * SLOPE_DELTA)
        for (segment in 0..LATHE_SEGMENTS) {
            val theta = 2f * Math.PI.toFloat() * segment / LATHE_SEGMENTS
            val c = cos(theta)
            val s = sin(theta)
            positions += listOf(radius * c, y, radius * s)
            val length = sqrt(1f + slope * slope)
            normals += listOf(c / length, -slope / length, s / length)
        }
    }
    val indices = gridIndices(LATHE_SAMPLES, LATHE_SEGMENTS)
    val half = jar.height * HALF
    val box = Box(0f, half, 0f, maxRadius, half, maxRadius)
    return buildMesh(engine, MeshData(positions.toFloatArray(), normals.toFloatArray(), indices), box)
}

/** (rows+1) x (columns+1) 격자 정점을 삼각형 두 개씩으로 잇는 인덱스. */
private fun gridIndices(rows: Int, columns: Int): ShortArray {
    val stride = columns + 1
    val indices = ShortArray(rows * columns * INDICES_PER_QUAD)
    var k = 0
    for (row in 0 until rows) {
        for (column in 0 until columns) {
            val a = row * stride + column
            val b = a + stride
            for (index in intArrayOf(a, b, a + 1, a + 1, b, b + 1)) indices[k++] = index.toShort()
        }
    }
    return indices
}

/** 정점 데이터 묶음. [uvs]는 텍스처를 입히는 메시만 준다 (정점마다 u, v). 없으면 UV 속성을 만들지 않는다. */
internal class MeshData(
    val positions: FloatArray,
    val normals: FloatArray,
    val indices: ShortArray,
    val uvs: FloatArray? = null,
)

internal fun buildMesh(engine: Engine, data: MeshData, box: Box): Mesh {
    val positions = data.positions
    val normals = data.normals
    val indices = data.indices
    val uvs = data.uvs
    val vertexCount = positions.size / XYZ
    val tangents = FloatArray(vertexCount * QUAT)
    for (v in 0 until vertexCount) normalToTangentFrame(normals, v * XYZ, tangents, v * QUAT)
    val builder = VertexBuffer.Builder()
        .bufferCount(if (uvs == null) 2 else UV_BUFFER + 1)
        .vertexCount(vertexCount)
        .attribute(VertexBuffer.VertexAttribute.POSITION, 0, VertexBuffer.AttributeType.FLOAT3, 0, XYZ * FLOAT_BYTES)
        .attribute(VertexBuffer.VertexAttribute.TANGENTS, 1, VertexBuffer.AttributeType.FLOAT4, 0, QUAT * FLOAT_BYTES)
    if (uvs != null) {
        builder.attribute(
            VertexBuffer.VertexAttribute.UV0,
            UV_BUFFER,
            VertexBuffer.AttributeType.FLOAT2,
            0,
            UV * FLOAT_BYTES,
        )
    }
    val vertexBuffer = builder.build(engine)
    vertexBuffer.setBufferAt(engine, 0, positions.toDirectBuffer())
    vertexBuffer.setBufferAt(engine, 1, tangents.toDirectBuffer())
    if (uvs != null) vertexBuffer.setBufferAt(engine, UV_BUFFER, uvs.toDirectBuffer())
    val indexBuffer = IndexBuffer.Builder()
        .indexCount(indices.size)
        .bufferType(IndexBuffer.Builder.IndexType.USHORT)
        .build(engine)
    indexBuffer.setBuffer(engine, indices.toDirectBuffer())
    return Mesh(vertexBuffer, indexBuffer, indices.size, box)
}

/**
 * 법선 하나를 Filament의 TANGENTS 속성(접선·종법선·법선을 담은 회전 쿼터니언)으로 바꾼다.
 * 조명 계산(lit 재질)에는 법선만 의미가 있으므로 접선은 법선에 수직인 아무 방향이면 된다.
 */
private fun normalToTangentFrame(normals: FloatArray, n: Int, out: FloatArray, o: Int) {
    val nx = normals[n]
    val ny = normals[n + 1]
    val nz = normals[n + 2]
    // 기준 축과 법선의 외적으로 접선을 만든다. 법선이 기준 축과 거의 평행하면 다른 축을 쓴다.
    val useX = abs(ny) > POLE_THRESHOLD
    val (rx, ry, rz) = if (useX) Triple(1f, 0f, 0f) else Triple(0f, 1f, 0f)
    var tx = ry * nz - rz * ny
    var ty = rz * nx - rx * nz
    var tz = rx * ny - ry * nx
    val tl = sqrt(tx * tx + ty * ty + tz * tz)
    tx /= tl
    ty /= tl
    tz /= tl
    val bx = ny * tz - nz * ty
    val by = nz * tx - nx * tz
    val bz = nx * ty - ny * tx
    matrixToQuaternion(floatArrayOf(tx, ty, tz, bx, by, bz, nx, ny, nz), out, o)
}

/** 열 우선 3x3 회전 행렬(열 = t, b, n) → 쿼터니언 (x, y, z, w), w >= 0. */
@Suppress("MagicNumber") // reason: 행렬 원소 인덱스와 표준 변환 공식의 상수
private fun matrixToQuaternion(m: FloatArray, out: FloatArray, o: Int) {
    val m00 = m[0]
    val m10 = m[1]
    val m20 = m[2]
    val m01 = m[3]
    val m11 = m[4]
    val m21 = m[5]
    val m02 = m[6]
    val m12 = m[7]
    val m22 = m[8]
    val trace = m00 + m11 + m22
    var x: Float
    var y: Float
    var z: Float
    var w: Float
    if (trace > 0f) {
        val s = sqrt(trace + 1f) * 2f
        w = 0.25f * s
        x = (m21 - m12) / s
        y = (m02 - m20) / s
        z = (m10 - m01) / s
    } else if (m00 > m11 && m00 > m22) {
        val s = sqrt(1f + m00 - m11 - m22) * 2f
        w = (m21 - m12) / s
        x = 0.25f * s
        y = (m01 + m10) / s
        z = (m02 + m20) / s
    } else if (m11 > m22) {
        val s = sqrt(1f + m11 - m00 - m22) * 2f
        w = (m02 - m20) / s
        x = (m01 + m10) / s
        y = 0.25f * s
        z = (m12 + m21) / s
    } else {
        val s = sqrt(1f + m22 - m00 - m11) * 2f
        w = (m10 - m01) / s
        x = (m02 + m20) / s
        y = (m12 + m21) / s
        z = 0.25f * s
    }
    if (w < 0f) {
        x = -x
        y = -y
        z = -z
        w = -w
    }
    out[o] = x
    out[o + 1] = y
    out[o + 2] = z
    out[o + QUAT - 1] = w
}

// flip()은 Buffer 타입으로 호출한다. FloatBuffer/ShortBuffer의 공변 반환 flip()은 API 33 미만 기기에 없어
// NoSuchMethodError가 날 수 있다 (minSdk 26).
private fun FloatArray.toDirectBuffer(): Buffer {
    val buffer: Buffer = ByteBuffer.allocateDirect(size * FLOAT_BYTES)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .put(this)
    return buffer.flip()
}

private fun ShortArray.toDirectBuffer(): Buffer {
    val buffer: Buffer = ByteBuffer.allocateDirect(size * SHORT_BYTES)
        .order(ByteOrder.nativeOrder())
        .asShortBuffer()
        .put(this)
    return buffer.flip()
}
