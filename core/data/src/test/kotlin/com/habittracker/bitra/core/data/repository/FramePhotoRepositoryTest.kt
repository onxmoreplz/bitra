package com.habittracker.bitra.core.data.repository

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.habittracker.bitra.core.data.photo.PhotoCodec
import com.habittracker.bitra.core.model.PhotoCrop
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.random.Random

/** 실제 그림 파일을 줄이고 자르는 것까지 확인한다 (Robolectric 네이티브 그래픽). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class)
class FramePhotoRepositoryTest {

    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val repository = FileFramePhotoRepository(context)

    @Test
    fun aBigPhotoIsCutToTheFrameAndCompressed() = runTest {
        // 압축이 잘 안 되는 자글자글한 그림
        val random = Random(1)
        val pixels = IntArray(WIDE * TALL) { Color.rgb(random.nextInt(256), random.nextInt(256), random.nextInt(256)) }
        val source = register(Bitmap.createBitmap(pixels, WIDE, TALL, Bitmap.Config.ARGB_8888))
        assertTrue(repository.place(source, PhotoCrop()))
        val file = File(checkNotNull(repository.photo.value).path)
        val saved = BitmapFactory.decodeFile(file.path)
        assertEquals(PhotoCodec.OUT_WIDTH, saved.width)
        assertEquals(PhotoCrop.ASPECT, saved.width.toFloat() / saved.height, 0.01f)
        val best = ByteArrayOutputStream().also { saved.compress(Bitmap.CompressFormat.JPEG, 100, it) }
        assertTrue(file.length() < best.size())
    }

    @Test
    fun theCropDecidesWhichPartIsKept() = runTest {
        val half = Bitmap.createBitmap(1000, 500, Bitmap.Config.ARGB_8888).apply {
            for (x in 0 until width) for (y in 0 until height) setPixel(x, y, if (x < 500) Color.RED else Color.BLUE)
        }
        repository.place(register(half), PhotoCrop(centerX = 0f))
        val saved = BitmapFactory.decodeFile(checkNotNull(repository.photo.value).path)
        assertTrue(Color.red(saved.getPixel(saved.width / 2, saved.height / 2)) > 200)
    }

    @Test
    fun aNewPhotoReplacesTheOldFileAndSurvivesARestart() = runTest {
        val source = register(Bitmap.createBitmap(80, 100, Bitmap.Config.ARGB_8888))
        repository.place(source, PhotoCrop())
        val first = checkNotNull(repository.photo.value)
        Thread.sleep(5)
        repository.place(source, PhotoCrop())
        val second = checkNotNull(repository.photo.value)
        assertNotEquals(first, second)
        assertFalse(File(first.path).exists())
        assertEquals(second, FileFramePhotoRepository(context).photo.value)
    }

    @Test
    fun removingEmptiesTheFrame() = runTest {
        repository.place(register(Bitmap.createBitmap(80, 100, Bitmap.Config.ARGB_8888)), PhotoCrop())
        val file = File(checkNotNull(repository.photo.value).path)
        repository.remove()
        assertNull(repository.photo.value)
        assertFalse(file.exists())
    }

    @Test
    fun aFileThatIsNotAPhotoIsRefused() = runTest {
        val uri = Uri.parse("content://photos/broken")
        shadowOf(context.contentResolver).registerInputStreamSupplier(uri) { "not a photo".byteInputStream() }
        assertNull(repository.open(uri.toString()))
        assertFalse(repository.place(uri.toString(), PhotoCrop()))
        assertNull(repository.photo.value)
    }

    private fun register(bitmap: Bitmap): String {
        val bytes = ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
        val uri = Uri.parse("content://photos/${bytes.size}")
        shadowOf(context.contentResolver).registerInputStreamSupplier(uri) { bytes.inputStream() }
        return uri.toString()
    }

    private companion object {
        const val WIDE = 2400
        const val TALL = 1600
    }
}
