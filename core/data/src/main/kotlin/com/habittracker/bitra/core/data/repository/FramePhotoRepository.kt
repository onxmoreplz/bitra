package com.habittracker.bitra.core.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import com.habittracker.bitra.core.data.photo.PhotoCodec
import com.habittracker.bitra.core.model.PhotoCrop
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 메인 선반의 액자에 넣은 사진 (2026-12-23). **이 기기에만 저장하고 서버로 보내지 않는다.** 원본은 그대로 두고,
 * 액자에 보이는 만큼만 잘라 작게 압축한 사본을 앱 전용 폴더에 둔다. 로그아웃·계정 삭제 때 함께 지운다.
 */
interface FramePhotoRepository {
    /** 액자에 넣은 사진. 없으면 null. */
    val photo: StateFlow<FramePhoto?>

    /** 고른 사진([source] = content Uri)을 자리를 맞춰 볼 만한 크기로 연다. 열 수 없으면 null. */
    suspend fun open(source: String): Bitmap?

    /** 고른 사진을 [crop] 대로 잘라 넣는다. 넣지 못했으면 false. */
    suspend fun place(source: String, crop: PhotoCrop): Boolean

    suspend fun remove()
}

/** 저장한 사진 파일. 새로 넣을 때마다 경로가 달라져 화면이 새 그림을 읽는다. */
data class FramePhoto(val path: String)

@Singleton
internal class FileFramePhotoRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) : FramePhotoRepository {
    private val folder = File(context.filesDir, FOLDER)
    private val saved = MutableStateFlow(files().maxByOrNull { it.name }?.let { FramePhoto(it.path) })
    override val photo: StateFlow<FramePhoto?> = saved.asStateFlow()

    override suspend fun open(source: String): Bitmap? = read(source, OPEN_SIDE)

    override suspend fun place(source: String, crop: PhotoCrop): Boolean {
        val original = read(source, PLACE_SIDE) ?: return false
        return withContext(Dispatchers.IO) {
            val old = files()
            val file = File(folder, "$PREFIX${System.currentTimeMillis()}.jpg")
            val written = attempt {
                folder.mkdirs()
                file.writeBytes(PhotoCodec.compress(PhotoCodec.crop(original, crop)))
            } != null
            if (written) {
                (old - file).forEach { it.delete() }
                saved.value = FramePhoto(file.path)
            }
            written
        }
    }

    override suspend fun remove() = withContext(Dispatchers.IO) {
        files().forEach { it.delete() }
        saved.value = null
    }

    private suspend fun read(source: String, side: Int): Bitmap? = withContext(Dispatchers.IO) {
        attempt { PhotoCodec.read(side) { context.contentResolver.openInputStream(Uri.parse(source)) } }
    }

    private fun files(): List<File> = folder.listFiles { file -> file.name.startsWith(PREFIX) }.orEmpty().toList()

    /** 사진이 지워졌거나 읽을 권한이 끝났거나 저장 공간이 없는 경우. 파일 이름은 로그에 남기지 않는다. */
    private inline fun <T> attempt(block: () -> T): T? = try {
        block()
    } catch (e: IOException) {
        Log.w(TAG, "사진을 읽거나 저장하지 못함", e)
        null
    } catch (e: SecurityException) {
        Log.w(TAG, "사진을 읽을 권한이 없음", e)
        null
    }

    private companion object {
        const val TAG = "FramePhoto"
        const val FOLDER = "frame"
        const val PREFIX = "photo-"

        /** 자리를 맞추는 화면에서 쓸 크기, 잘라 저장할 때 읽을 크기 (긴 변 px). */
        const val OPEN_SIDE = 1400
        const val PLACE_SIDE = 2400
    }
}
