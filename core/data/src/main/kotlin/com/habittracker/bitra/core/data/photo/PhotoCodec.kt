package com.habittracker.bitra.core.data.photo

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import androidx.exifinterface.media.ExifInterface
import com.habittracker.bitra.core.model.PhotoCrop
import java.io.ByteArrayOutputStream
import java.io.InputStream
import kotlin.math.max
import kotlin.math.roundToInt

/** 큰 사진을 메모리에 다 펼치지 않고 줄여 읽고, 액자에 맞게 잘라 작은 JPEG 로 만든다. */
internal object PhotoCodec {

    /** 긴 변이 [side] px 보다 너무 작아지지 않는 만큼 줄여 읽고, 찍은 방향대로 바로 세운다. 사진이 아니면 null. */
    fun read(side: Int, open: () -> InputStream?): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open()?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleFor(max(bounds.outWidth, bounds.outHeight), side)
        }
        val bitmap = open()?.use { BitmapFactory.decodeStream(it, null, options) }
        val degrees = bitmap?.let { open()?.use { ExifInterface(it).rotationDegrees } } ?: 0
        return if (degrees == 0) bitmap else bitmap?.rotated(degrees)
    }

    private fun Bitmap.rotated(degrees: Int): Bitmap =
        Bitmap.createBitmap(this, 0, 0, width, height, Matrix().apply { postRotate(degrees.toFloat()) }, true)

    /** 액자에 보일 자리만 [OUT_WIDTH] 폭 이하로 그린다. 투명한 그림은 흰 종이 위에 얹는다. */
    fun crop(bitmap: Bitmap, crop: PhotoCrop): Bitmap {
        val window = crop.window(bitmap.width, bitmap.height)
        val width = window.width.coerceAtMost(OUT_WIDTH.toFloat()).roundToInt().coerceAtLeast(1)
        val height = (width / PhotoCrop.ASPECT).roundToInt()
        val source = Rect(
            window.left.roundToInt(),
            window.top.roundToInt(),
            (window.left + window.width).roundToInt(),
            (window.top + window.height).roundToInt(),
        )
        return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also { out ->
            Canvas(out).apply {
                drawColor(Color.WHITE)
                drawBitmap(bitmap, source, Rect(0, 0, width, height), Paint(Paint.FILTER_BITMAP_FLAG))
            }
        }
    }

    /** [MAX_BYTES] 에 들 때까지 화질을 낮춰 가며 JPEG 로 만든다. */
    fun compress(bitmap: Bitmap): ByteArray {
        var quality = FIRST_QUALITY
        var bytes = jpeg(bitmap, quality)
        while (bytes.size > MAX_BYTES && quality > LAST_QUALITY) {
            quality -= QUALITY_STEP
            bytes = jpeg(bitmap, quality)
        }
        return bytes
    }

    private fun jpeg(bitmap: Bitmap, quality: Int): ByteArray =
        ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.JPEG, quality, it) }.toByteArray()

    private fun sampleFor(longest: Int, side: Int): Int {
        var sample = 1
        while (longest / (sample * 2) >= side) sample *= 2
        return sample
    }

    /** 액자 화면의 사진 자리가 270dp 쯤이라 고해상도 폰에서도 또렷한 크기. */
    const val OUT_WIDTH = 800
    const val MAX_BYTES = 200 * 1024
    private const val FIRST_QUALITY = 88
    private const val LAST_QUALITY = 56
    private const val QUALITY_STEP = 8
}
