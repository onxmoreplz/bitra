package com.habittracker.bitra.feature.habitlist

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.FrameOpening
import com.habittracker.bitra.core.designsystem.component.drawFramedPhoto
import com.habittracker.bitra.core.designsystem.component.rememberFramePicture

/** 살짝 틀어 세운 작은 스탠드 액자. 넣은 사진이 없으면 더하기가 찍힌 그림이 들어 있다. 누르면 액자 화면이 열린다. */
@Composable
internal fun ShelfFrame(photoPath: String?, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val frame = ImageBitmap.imageResource(R.drawable.photo_frame)
    // 폭 40dp 쯤으로 보이므로 저장한 사진(800px)을 1/4 로 읽는다
    val picture = rememberFramePicture(photoPath, sample = 4)
    val label = stringResource(R.string.habit_list_photo_frame)
    Canvas(
        modifier = modifier
            .size(width = 110.dp, height = 92.dp)
            .clickable(role = Role.Button, onClick = onOpen)
            .semantics { contentDescription = label },
    ) { drawFramedPhoto(frame, Opening, picture) }
}

/** 그림에서 액자 밑 아래의 그림자 자리. 이만큼 내려야 판자에 닿는다. */
internal val ShelfFrameBelow = 22.dp

/** `photo_frame` 그림의 사진 자리 (render_photo_frame.py 가 출력한 값). */
private val Opening = FrameOpening(
    topLeft = Offset(0.3093f, 0.1881f),
    topRight = Offset(0.6513f, 0.1641f),
    bottomLeft = Offset(0.3245f, 0.7278f),
)
