package com.habittracker.bitra.core.designsystem.component

import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.habittracker.bitra.core.designsystem.R
import com.habittracker.bitra.core.model.PhotoCrop
import com.habittracker.bitra.core.model.PhotoWindow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * 액자 그림에서 사진이 들어갈 자리: 세 모서리(그림 크기에 대한 비율). 살짝 틀어 세운 액자라 기운 네모일 수 있다.
 * 값은 `scripts/main/render_photo_frame.py` 가 출력한다.
 */
class FrameOpening(val topLeft: Offset, val topRight: Offset, val bottomLeft: Offset)

/** 액자에 보일 그림: 넣은 사진([path]), 없으면 처음부터 들어 있는 그림. 사진을 읽는 동안에는 null. */
@Composable
fun rememberFramePicture(path: String?, sample: Int = 1): ImageBitmap? {
    if (path == null) {
        val resources = LocalContext.current.resources
        // 사진처럼 줄여 읽는다: 몇 배 큰 그림을 한 번에 줄여 그리면 둥근 선이 자글거린다
        return remember(resources, sample) {
            val options = BitmapFactory.Options().apply {
                inScaled = false
                inSampleSize = sample
            }
            BitmapFactory.decodeResource(resources, R.drawable.frame_print, options)
                .apply { setHasMipMap(true) }
                .asImageBitmap()
        }
    }
    val picture by produceState<ImageBitmap?>(initialValue = null, path, sample) {
        value = withContext(Dispatchers.IO) {
            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(path, options)?.apply { setHasMipMap(true) }?.asImageBitmap()
        }
    }
    return picture
}

/**
 * 액자와 그 안의 사진. [frame] 그림은 사진 자리가 비어 있고 틀 그늘과 유리에 비친 빛만 있어, 사진을 먼저 그리고 위에 얹는다.
 * [window] 는 사진에서 보일 자리이고, 없으면 가운데를 액자 비율로 본다 (4:5 로 저장해 둔 예전 사진도 찌그러지지 않는다).
 */
fun DrawScope.drawFramedPhoto(
    frame: ImageBitmap,
    opening: FrameOpening,
    picture: ImageBitmap?,
    window: PhotoWindow? = null,
) {
    val origin = Offset(opening.topLeft.x * size.width, opening.topLeft.y * size.height)
    val across = Offset(opening.topRight.x * size.width, opening.topRight.y * size.height) - origin
    val down = Offset(opening.bottomLeft.x * size.width, opening.bottomLeft.y * size.height) - origin
    // 1×1 네모를 기운 자리로 옮기는 변환. 그림은 정수 크기로만 그릴 수 있어 [GRID] 칸으로 나눠 센다
    val placed = Matrix().apply {
        values[Matrix.ScaleX] = across.x / GRID
        values[Matrix.SkewY] = across.y / GRID
        values[Matrix.SkewX] = down.x / GRID
        values[Matrix.ScaleY] = down.y / GRID
        values[Matrix.TranslateX] = origin.x
        values[Matrix.TranslateY] = origin.y
    }
    withTransform({ transform(placed) }) {
        val target = IntSize(GRID, GRID)
        if (picture == null) {
            drawRect(PaperFill, size = Size(GRID.toFloat(), GRID.toFloat()))
        } else {
            val seen = window ?: PhotoCrop().window(picture.width, picture.height)
            drawImage(
                image = picture,
                srcOffset = IntOffset(seen.left.roundToInt(), seen.top.roundToInt()),
                srcSize = IntSize(seen.width.roundToInt(), seen.height.roundToInt()),
                dstSize = target,
                filterQuality = FilterQuality.High,
            )
        }
    }
    drawImage(
        image = frame,
        dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
        filterQuality = FilterQuality.High,
    )
}

private const val GRID = 1000

/** 사진을 읽는 짧은 동안 보이는 종이. */
private val PaperFill = Color(0xFFF3F2EF)
