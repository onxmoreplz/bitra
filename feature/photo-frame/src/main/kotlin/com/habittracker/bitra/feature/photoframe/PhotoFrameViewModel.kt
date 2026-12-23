package com.habittracker.bitra.feature.photoframe

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.habittracker.bitra.core.data.repository.FramePhotoRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PhotoFrameViewModel @Inject constructor(private val repository: FramePhotoRepository) : ViewModel() {

    private val mutableState = MutableStateFlow(PhotoFrameState())
    val state: StateFlow<PhotoFrameState> = mutableState.asStateFlow()

    private val sideEffects = Channel<PhotoFrameSideEffect>(Channel.BUFFERED)
    val sideEffect: Flow<PhotoFrameSideEffect> = sideEffects.receiveAsFlow()

    init {
        repository.photo
            .onEach { photo -> mutableState.update { it.copy(photo = photo) } }
            .launchIn(viewModelScope)
    }

    fun onIntent(intent: PhotoFrameIntent) {
        val before = state.value
        mutableState.update { PhotoFrameReducer.reduce(it, intent) }
        when (intent) {
            is PhotoFrameIntent.PickPhoto -> viewModelScope.launch {
                val image = repository.open(intent.source)
                mutableState.update { PhotoFrameReducer.opened(it, intent.source, image) }
            }
            PhotoFrameIntent.PlacePhoto -> before.picked?.takeUnless { before.isBusy }?.let(::place)
            PhotoFrameIntent.RemovePhoto -> viewModelScope.launch { repository.remove() }
            is PhotoFrameIntent.AdjustPhoto, PhotoFrameIntent.CancelPick -> Unit
        }
    }

    private fun place(picked: PickedPhoto) {
        viewModelScope.launch {
            val placed = repository.place(picked.source, picked.crop)
            mutableState.update { PhotoFrameReducer.placed(it, placed) }
            if (placed) sideEffects.send(PhotoFrameSideEffect.PhotoPlaced)
        }
    }
}

/** 상태 전이 (MVI-03). */
internal object PhotoFrameReducer {

    fun reduce(state: PhotoFrameState, intent: PhotoFrameIntent): PhotoFrameState = when (intent) {
        is PhotoFrameIntent.PickPhoto -> state.copy(isBusy = true, failed = false)
        is PhotoFrameIntent.AdjustPhoto -> state.picked?.takeUnless { state.isBusy }?.let { picked ->
            val crop = picked.crop.adjusted(
                width = picked.image.width,
                height = picked.image.height,
                panX = intent.panX,
                panY = intent.panY,
                zoomBy = intent.zoomBy,
            )
            state.copy(picked = picked.copy(crop = crop))
        } ?: state
        PhotoFrameIntent.PlacePhoto -> state.copy(isBusy = state.picked != null)
        PhotoFrameIntent.CancelPick -> state.copy(picked = null)
        PhotoFrameIntent.RemovePhoto -> state.copy(failed = false)
    }

    /** 고른 사진을 열었다. 열지 못했으면([image] == null) 보던 것을 그대로 두고 알린다. */
    fun opened(state: PhotoFrameState, source: String, image: Bitmap?): PhotoFrameState = state.copy(
        isBusy = false,
        failed = image == null,
        picked = image?.let { PickedPhoto(source, it) } ?: state.picked,
    )

    fun placed(state: PhotoFrameState, success: Boolean): PhotoFrameState = state.copy(
        isBusy = false,
        failed = !success,
        picked = state.picked.takeUnless { success },
    )
}
