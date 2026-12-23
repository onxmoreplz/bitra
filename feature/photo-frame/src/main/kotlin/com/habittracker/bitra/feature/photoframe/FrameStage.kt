package com.habittracker.bitra.feature.photoframe

import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.FrameOpening
import com.habittracker.bitra.core.designsystem.component.drawFramedPhoto
import com.habittracker.bitra.core.designsystem.component.rememberFramePicture

/** 남는 자리 가운데에 건 큰 액자. 고른 사진이 있으면 손가락으로 끌고 벌려 자리를 맞춘다. */
@Composable
internal fun FrameStage(
    state: PhotoFrameState,
    onAdjust: (panX: Float, panY: Float, zoomBy: Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val picked = state.picked
    val frame = ImageBitmap.imageResource(R.drawable.photo_frame_large)
    val current = rememberFramePicture(state.photo?.path)
    val picture = remember(picked?.image) { picked?.image?.asImageBitmap() } ?: current
    val window = picked?.let { it.crop.window(it.image.width, it.image.height) }
    val description = stringResource(
        if (state.photo == null && picked == null) R.string.photo_frame_art else R.string.photo_frame_photo,
    )
    Box(contentAlignment = Alignment.Center, modifier = modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
        Spacer(
            modifier = Modifier
                .aspectRatio(FRAME_ASPECT)
                .adjustable(enabled = picked != null, onAdjust = onAdjust)
                .semantics { contentDescription = description }
                .drawBehind { drawFramedPhoto(frame, Opening, picture, window) },
        )
    }
}

/** 끌기·벌리기를 사진 자리 크기에 대한 비율로 알린다. */
@Composable
private fun Modifier.adjustable(enabled: Boolean, onAdjust: (Float, Float, Float) -> Unit): Modifier {
    val currentOnAdjust by rememberUpdatedState(onAdjust)
    if (!enabled) return this
    return pointerInput(Unit) {
        val width = size.width * (Opening.topRight.x - Opening.topLeft.x)
        val height = size.height * (Opening.bottomLeft.y - Opening.topLeft.y)
        detectTransformGestures { _, pan, zoom, _ -> currentOnAdjust(pan.x / width, pan.y / height, zoom) }
    }
}

/** `photo_frame_large` 그림의 폭 : 높이와 사진 자리 (render_photo_frame.py 가 출력한 값). */
private const val FRAME_ASPECT = 988f / 1066f
private val Opening = FrameOpening(
    topLeft = Offset(0.2569f, 0.2503f),
    topRight = Offset(0.7431f, 0.2503f),
    bottomLeft = Offset(0.2569f, 0.701f),
)
