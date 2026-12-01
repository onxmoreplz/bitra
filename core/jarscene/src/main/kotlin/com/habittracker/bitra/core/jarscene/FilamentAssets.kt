package com.habittracker.bitra.core.jarscene

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.google.android.filament.Engine
import com.google.android.filament.Texture
import com.google.android.filament.android.TextureHelper
import com.google.android.filament.utils.KTX1Loader
import com.google.android.filament.utils.Utils
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** 반사 큐브맵과 확산광 구면 조화(SH, 3밴드 = 27개 값). */
internal class Ibl(val reflections: Texture, val sphericalHarmonics: FloatArray)

/**
 * cmgen `--format=ktx --deploy` 가 만든 `*_ibl.ktx` (KTX 1, R11F_G11F_B10F 큐브맵, 밉맵 포함)를 읽는다.
 *
 * 직접 파싱해 `Texture.setImage`로 올리면 밉 1단계부터 크기 검증이 실패한다.
 * (Filament 1.74 JNI가 영역 높이를 밉 단계만큼 한 번 더 줄여 필요한 바이트 수를 잘못 계산함 — 실기기 크래시로 확인)
 * 그래서 네이티브 KTX 로더(filament-utils)에 맡긴다. 확산광 SH도 파일의 "sh" 키-값에서 로더가 읽어 준다.
 */
internal fun loadIbl(engine: Engine, assets: AssetManager, path: String): Ibl {
    Utils.init()
    val bytes = assets.open(path).use { it.readBytes() }
    val buffer = ByteBuffer.allocateDirect(bytes.size).order(ByteOrder.nativeOrder()).put(bytes)
    buffer.flip()
    val sphericalHarmonics = checkNotNull(KTX1Loader.getSphericalHarmonics(buffer)) { "$path: KTX has no spherical harmonics" }
    return Ibl(KTX1Loader.createTexture(engine, buffer), sphericalHarmonics)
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
