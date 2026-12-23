package com.habittracker.bitra.feature.photoframe

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.tooling.preview.Preview
import com.habittracker.bitra.core.data.repository.FramePhoto
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme

private const val SAMPLE_WIDTH = 1200
private const val SAMPLE_HEIGHT = 800
private const val SAMPLE_SUN_RADIUS = 100f
private const val SAMPLE_SKY = 0xFFF2C9A1.toInt()
private const val SAMPLE_SEA = 0xFF5E8598.toInt()
private const val SAMPLE_SUN = 0xFFFFF3DC.toInt()

/** 가로로 찍은 노을 바다 (코드로 그린 견본). */
private fun sampleImage(): Bitmap = Bitmap.createBitmap(SAMPLE_WIDTH, SAMPLE_HEIGHT, Bitmap.Config.ARGB_8888).also {
    val bottom = SAMPLE_HEIGHT.toFloat()
    val sky = Paint().apply {
        shader = LinearGradient(0f, 0f, 0f, bottom, SAMPLE_SKY, SAMPLE_SEA, Shader.TileMode.CLAMP)
    }
    Canvas(it).apply {
        drawRect(0f, 0f, SAMPLE_WIDTH.toFloat(), bottom, sky)
        val sun = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = SAMPLE_SUN }
        drawCircle(SAMPLE_WIDTH / 2f, bottom / 2, SAMPLE_SUN_RADIUS, sun)
    }
}

/** 사진을 넣기 전. */
@Preview(widthDp = 390, heightDp = 805)
@Composable
internal fun PhotoFrameEmptyPreview() = FramePreview(PhotoFrameState())

/** 고른 사진의 자리를 맞추는 중. */
@Preview(widthDp = 390, heightDp = 805)
@Composable
internal fun PhotoFrameAdjustPreview() =
    FramePreview(PhotoFrameState(picked = PickedPhoto("sample", remember { sampleImage() })))

/** 사진이 들어 있다 (프리뷰에는 파일이 없어 종이만 보인다). */
@Preview(widthDp = 390, heightDp = 805)
@Composable
internal fun PhotoFrameFilledPreview() = FramePreview(PhotoFrameState(photo = FramePhoto("none"), failed = true))

@Composable
private fun FramePreview(state: PhotoFrameState) {
    HabitTrackerTheme { PhotoFrameScreen(state = state, onIntent = {}, onChoosePhoto = {}, onBack = {}) }
}
