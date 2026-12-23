package com.habittracker.bitra.core.testing.repository

import android.graphics.Bitmap
import com.habittracker.bitra.core.data.repository.FramePhoto
import com.habittracker.bitra.core.data.repository.FramePhotoRepository
import com.habittracker.bitra.core.model.PhotoCrop
import kotlinx.coroutines.flow.MutableStateFlow

/** 메모리에 담는 액자 사진. [opens] 가 null 이면 고른 사진을 열 수 없는 경우다. */
class TestFramePhotoRepository(photo: FramePhoto? = null, var opens: Bitmap? = null) : FramePhotoRepository {
    override val photo = MutableStateFlow(photo)

    /** 마지막으로 넣은 자리. */
    var placedCrop: PhotoCrop? = null

    override suspend fun open(source: String): Bitmap? = opens

    override suspend fun place(source: String, crop: PhotoCrop): Boolean {
        if (opens == null) return false
        placedCrop = crop
        photo.value = FramePhoto(source)
        return true
    }

    override suspend fun remove() {
        photo.value = null
    }
}
