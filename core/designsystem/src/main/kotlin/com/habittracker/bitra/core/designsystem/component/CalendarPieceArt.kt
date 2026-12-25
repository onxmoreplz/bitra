package com.habittracker.bitra.core.designsystem.component

import android.content.res.Resources
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext

/** 달력 칸에 작게 놓는 아이콘 그림들. 한 달에 여러 번 쓰므로 한 번만 읽어 둔다. */
@Immutable
class CalendarPieceArt internal constructor(internal val images: Map<CalendarPiece, ImageBitmap>)

@Composable
fun rememberCalendarPieceArt(): CalendarPieceArt {
    val resources = LocalContext.current.resources
    return remember(resources) {
        CalendarPieceArt(CalendarPiece.entries.associateWith { resources.loadArt(it.image) })
    }
}

/** 아이콘 하나. 꾸밈이라 읽어 주지 않는다: 이름은 날짜 칸이 읽는다. */
@Composable
fun CalendarPieceImage(art: CalendarPieceArt, piece: CalendarPiece, modifier: Modifier = Modifier) {
    val image = art.images.getValue(piece)
    Spacer(modifier = modifier.drawBehind { drawCentered(image, center, size) })
}

/** 몇 배로 줄여 그리는 그림이라 밉맵을 켜 자글거리지 않게 한다. */
private fun Resources.loadArt(@DrawableRes id: Int): ImageBitmap {
    val options = BitmapFactory.Options().apply { inScaled = false }
    return BitmapFactory.decodeResource(this, id, options).apply { setHasMipMap(true) }.asImageBitmap()
}
