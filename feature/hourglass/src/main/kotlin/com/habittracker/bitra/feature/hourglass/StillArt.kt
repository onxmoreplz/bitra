package com.habittracker.bitra.feature.hourglass

import android.content.res.Resources
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** 모래시계 화면의 그림 한 벌. 해가 높을 때([high])와 낮을 때([low])의 정물, 눈금이 아래·위에 있는 유리, 모래 알갱이. */
internal class StillArt(
    val high: ImageBitmap,
    val low: ImageBitmap,
    val glassDown: ImageBitmap,
    val glassUp: ImageBitmap,
    val grain: ImageBitmap,
) {
    companion object {
        fun load(resources: Resources, wide: Boolean): StillArt {
            fun read(@DrawableRes id: Int) = ImageBitmap.imageResource(resources, id)
            return StillArt(
                high = read(if (wide) R.drawable.still_wide_high else R.drawable.still_phone_high),
                low = read(if (wide) R.drawable.still_wide_low else R.drawable.still_phone_low),
                glassDown = read(R.drawable.glass_down),
                glassUp = read(R.drawable.glass_up),
                grain = read(R.drawable.sand_grain),
            )
        }
    }
}

/**
 * 큰 그림을 화면 밖 스레드에서 읽는다: 화면이 밀려 들어오는 동안 멈칫하지 않게. 읽는 동안은 null 이고 벽 색만 보인다.
 * [blocking] 은 프리뷰와 캡처 테스트에서만 쓴다: 첫 프레임부터 그림이 있어야 한다.
 */
@Composable
internal fun rememberStillArt(wide: Boolean, blocking: Boolean): State<StillArt?> {
    val resources = LocalContext.current.resources
    return produceState(if (blocking) StillArt.load(resources, wide) else null, wide) {
        if (!blocking) value = withContext(Dispatchers.IO) { StillArt.load(resources, wide) }
    }
}
