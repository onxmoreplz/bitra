package com.habittracker.bitra.core.jarscene

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.google.android.filament.Engine
import com.google.android.filament.Texture
import com.google.android.filament.android.TextureHelper
import java.nio.ByteBuffer
import java.nio.ByteOrder

private const val KTX_IDENTIFIER_BYTES = 12
private const val KTX_ENDIAN_MARK = 0x04030201
private const val KTX_HEADER_FIELDS_BEFORE_SIZE = 5
private const val KTX_HEADER_FIELDS_AFTER_SIZE = 3
private const val CUBE_FACES = 6
private const val SH_BANDS = 3
private const val SH_FLOATS = SH_BANDS * SH_BANDS * 3
private const val SH_KEY = "sh"
private const val PADDING = 4

/** 반사 큐브맵과 확산광 구면 조화(SH, 3밴드 = 27개 값). */
internal class Ibl(val reflections: Texture, val sphericalHarmonics: FloatArray)

/**
 * cmgen `--format=ktx --deploy` 가 만든 `*_ibl.ktx` (KTX 1, R11F_G11F_B10F 큐브맵, 밉맵 포함)를 읽는다.
 *
 * filament-utils(KTX1Loader)를 추가하면 네이티브 라이브러리가 ABI마다 늘어서, 형식이 단순한 이 파일만 직접 읽는다.
 * 확산광 SH는 cmgen이 파일의 키-값 영역에 "sh" 로 넣어 둔다.
 */
internal fun loadIbl(engine: Engine, assets: AssetManager, path: String): Ibl {
    val bytes = assets.open(path).use { it.readBytes() }
    val data = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
    data.position(KTX_IDENTIFIER_BYTES)
    check(data.int == KTX_ENDIAN_MARK) { "$path: not a little-endian KTX 1 file" }
    repeat(KTX_HEADER_FIELDS_BEFORE_SIZE) { data.int } // glType, glTypeSize, glFormat, glInternalFormat, glBaseInternalFormat
    val size = data.int
    repeat(KTX_HEADER_FIELDS_AFTER_SIZE) { data.int } // pixelHeight, pixelDepth, numberOfArrayElements
    check(data.int == CUBE_FACES) { "$path: not a cubemap" }
    val levels = data.int
    val sphericalHarmonics = readSphericalHarmonics(data, keyValueBytes = data.int)

    val texture = Texture.Builder()
        .width(size)
        .height(size)
        .levels(levels)
        .sampler(Texture.Sampler.SAMPLER_CUBEMAP)
        .format(Texture.InternalFormat.R11F_G11F_B10F)
        .build(engine)
    for (level in 0 until levels) {
        // KTX 1 큐브맵: 밉 단계마다 면 하나의 바이트 수, 이어서 +X -X +Y -Y +Z -Z 순서의 면 6장
        val faceBytes = data.int
        val levelBytes = faceBytes * CUBE_FACES
        val buffer = ByteBuffer.allocateDirect(levelBytes).put(bytes, data.position(), levelBytes)
        buffer.flip()
        data.position(data.position() + levelBytes)
        val dimension = maxOf(1, size shr level)
        val pixels = Texture.PixelBufferDescriptor(buffer, Texture.Format.RGB, Texture.Type.UINT_10F_11F_11F_REV)
        // 큐브맵은 6층짜리 2D 배열처럼 올린다 (zoffset 0, depth 6)
        texture.setImage(engine, level, 0, 0, 0, dimension, dimension, CUBE_FACES, pixels)
    }
    return Ibl(texture, sphericalHarmonics)
}

/** 키-값 영역에서 "sh" 값을 찾아 27개 float으로 읽는다. 값은 공백으로 구분된 텍스트다. */
private fun readSphericalHarmonics(data: ByteBuffer, keyValueBytes: Int): FloatArray {
    val end = data.position() + keyValueBytes
    var result: FloatArray? = null
    while (data.position() < end) {
        val length = data.int
        val entry = ByteArray(length).also { data.get(it) }
        data.position(data.position() + (PADDING - length % PADDING) % PADDING)
        val separator = entry.indexOf(0)
        if (separator > 0 && String(entry, 0, separator, Charsets.US_ASCII) == SH_KEY) {
            val text = String(entry, separator + 1, length - separator - 1, Charsets.US_ASCII)
            result = text.trim('\u0000', ' ', '\n').split(Regex("\\s+")).map { it.toFloat() }.toFloatArray()
        }
    }
    data.position(end)
    return checkNotNull(result) { "KTX has no spherical harmonics" }.also {
        check(it.size == SH_FLOATS) { "expected $SH_FLOATS SH values, got ${it.size}" }
    }
}

/**
 * assets 의 이미지를 밉맵이 있는 2D 텍스처로 올린다. 색 텍스처는 [srgb] = true (셰이더가 선형으로 바꿔 읽는다),
 * 거칠기처럼 값 자체인 텍스처는 false.
 */
internal fun loadTexture(engine: Engine, assets: AssetManager, path: String, srgb: Boolean): Texture {
    val options = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
    val bitmap = assets.open(path).use { BitmapFactory.decodeStream(it, null, options) }
        ?: error("cannot decode $path")
    val levels = Int.SIZE_BITS - Integer.numberOfLeadingZeros(maxOf(bitmap.width, bitmap.height))
    val texture = Texture.Builder()
        .width(bitmap.width)
        .height(bitmap.height)
        .levels(levels)
        .sampler(Texture.Sampler.SAMPLER_2D)
        .format(if (srgb) Texture.InternalFormat.SRGB8_A8 else Texture.InternalFormat.RGBA8)
        // generateMipmaps 는 이 플래그가 있어야 한다. 없으면 IllegalArgumentException (실기기 크래시로 확인)
        .usage(Texture.Usage.DEFAULT or Texture.Usage.GEN_MIPMAPPABLE)
        .build(engine)
    TextureHelper.setBitmap(engine, texture, 0, bitmap)
    texture.generateMipmaps(engine)
    return texture
}
