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

/** 기념일 구슬을 보이는 크기. 그림(480px)을 몇 분의 1로 줄여 읽을지 정한다. */
enum class EventBeadSize(internal val shrink: Int) {
    /** 장식장의 한 칸. */
    SLOT(HALF_SIZE),

    /** 멀리 보이는 작은 장식장. */
    SMALL(IN_JAR),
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

/** 나란히 보일 기념일 구슬 몇 알 (List 를 인자로 받으면 Compose 가 안정성을 못 안다). */
@Immutable
data class EventBeadRow(val beads: List<EventBead>)

/** 작게 보이는 몇 알의 그림만 화면 밖에서 읽는다. */
@Composable
fun rememberEventBeadImages(row: EventBeadRow): EventBeadImages {
    val resources = LocalContext.current.resources
    val images by produceState(EventBeadImages(emptyMap()), row, resources) {
        value = withContext(Dispatchers.IO) {
            EventBeadImages(row.beads.associateWith { pictureOf(resources.eventBeadImage(it, IN_JAR)) })
        }
    }
    return images
}

/** 모든 구슬의 그림을 화면 밖에서 읽는다. 서른 장을 화면 스레드에서 풀면 화면이 열리다 멈칫한다. */
@Composable
fun rememberEventBeadImages(size: EventBeadSize): EventBeadImages {
    val resources = LocalContext.current.resources
    val images by produceState(EventBeadImages(emptyMap()), size, resources) {
        value = withContext(Dispatchers.IO) {
            EventBeadImages(EventBead.entries.associateWith { pictureOf(resources.eventBeadImage(it, size.shrink)) })
        }
    }
    return images
}
