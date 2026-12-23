package com.habittracker.bitra.feature.photoframe

import android.graphics.Bitmap
import com.habittracker.bitra.core.data.repository.FramePhoto
import com.habittracker.bitra.core.model.PhotoCrop

/** 액자 화면 (2026-12-23): 메인 선반의 작은 액자를 크게 보고, 사진을 넣고 뺀다. */
data class PhotoFrameState(
    /** 지금 액자에 든 사진. */
    val photo: FramePhoto? = null,
    /** 방금 고른 사진. 있으면 자리를 맞추는 중이다. */
    val picked: PickedPhoto? = null,
    /** 사진을 열거나 저장하는 중. */
    val isBusy: Boolean = false,
    /** 고른 사진을 열거나 넣지 못했다. */
    val failed: Boolean = false,
)

/** 고른 사진과, 액자에 보일 자리. */
data class PickedPhoto(val source: String, val image: Bitmap, val crop: PhotoCrop = PhotoCrop())

sealed interface PhotoFrameIntent {
    /** 시스템 사진 선택 창에서 골랐다. */
    data class PickPhoto(val source: String) : PhotoFrameIntent

    /** 끌거나 벌렸다. [panX]·[panY] 는 사진 자리 크기에 대한 비율. */
    data class AdjustPhoto(val panX: Float, val panY: Float, val zoomBy: Float) : PhotoFrameIntent

    data object PlacePhoto : PhotoFrameIntent

    data object CancelPick : PhotoFrameIntent

    data object RemovePhoto : PhotoFrameIntent
}

sealed interface PhotoFrameSideEffect {
    /** 사진을 넣었다: 선반에 놓인 모습을 보러 메인으로 돌아간다. */
    data object PhotoPlaced : PhotoFrameSideEffect
}
