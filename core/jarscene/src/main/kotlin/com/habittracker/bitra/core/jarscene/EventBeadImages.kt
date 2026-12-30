package com.habittracker.bitra.core.jarscene

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalContext
import com.habittracker.bitra.core.model.EventBead
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** 구슬 그림 한 장. [foot] 은 그림 위에서 구슬의 밑까지의 비율이다: 귀가 솟은 구슬은 작게 찍혀 아래에 빈 곳이 있다. */
@Immutable
class EventBeadPicture internal constructor(val image: ImageBitmap, val foot: Float)

private fun pictureOf(image: ImageBitmap): EventBeadPicture {
    val pixels = image.toPixelMap()
    val lowest = (image.height - 1 downTo 0).firstOrNull { y ->
        (0 until image.width).any { x -> pixels[x, y].alpha > SOLID }
    } ?: (image.height - 1)
    return EventBeadPicture(image, foot = (lowest + 1f) / image.height)
}

/** 병 밖에 크게 보이는 기념일 구슬 그림들. 읽는 동안은 비어 있다. */
@Immutable
class EventBeadImages internal constructor(private val images: Map<EventBead, EventBeadPicture>) {
    operator fun get(bead: EventBead): EventBeadPicture? = images[bead]
}

private const val FULL = 1
private const val HALF_SIZE = 2
private const val SOLID = 0.5f

/** 한 알만 크게 볼 때의 그림. 읽는 동안은 null. */
@Composable
fun rememberEventBeadPicture(bead: EventBead): EventBeadPicture? {
    val resources = LocalContext.current.resources
    val image by produceState<EventBeadPicture?>(null, bead, resources) {
        value = withContext(Dispatchers.IO) { pictureOf(resources.eventBeadImage(bead, FULL)) }
    }
    return image
}

/** 모든 구슬의 그림을 화면 밖에서 읽는다. 서른 장을 화면 스레드에서 풀면 화면이 열리다 멈칫한다. */
@Composable
fun rememberEventBeadImages(): EventBeadImages {
    val resources = LocalContext.current.resources
    val images by produceState(EventBeadImages(emptyMap()), resources) {
        value = withContext(Dispatchers.IO) {
            EventBeadImages(EventBead.entries.associateWith { pictureOf(resources.eventBeadImage(it, HALF_SIZE)) })
        }
    }
    return images
}
