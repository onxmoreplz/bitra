package com.habittracker.bitra.core.jarscene

import android.content.Context
import androidx.compose.ui.graphics.ImageBitmap
import com.habittracker.bitra.core.model.BeadColor
import com.habittracker.bitra.core.model.EventBead
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** 봉인한 병 그림을 가리는 값. 같은 색 차례와 크기의 병은 모습이 같아 그림 한 장을 나눠 쓴다. */
data class SealedJar(
    val beadColors: List<BeadColor>,
    val widthPx: Int,
    /** 기념일 구슬의 자리와 모양. */
    val events: Map<Int, EventBead> = emptyMap(),
) {
    val capacity: Int get() = beadColors.size
}

/**
 * 다 채워 봉인한 병을 비트맵 한 장으로 그려 기억한다 (2026-12-27). 보관함처럼 작은 병이 한 화면에 수십 개 놓이는 곳에서 쓴다:
 * 병마다 장면([JarScene])을 두면 유리·구슬·마개 수백 번을 병 수만큼 그리게 된다.
 * 병 밑의 그늘은 그리지 않는다. 크기는 [JAR_BITMAP_ASPECT]·[JAR_BITMAP_FLOOR]·[JAR_BITMAP_VISIBLE] 로 맞춘다.
 */
object SealedJarImages {
    private const val MAX_IMAGES = 32
    private val drawing = Mutex()

    private val images = object : LinkedHashMap<SealedJar, ImageBitmap>(MAX_IMAGES, LOAD_FACTOR, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<SealedJar, ImageBitmap>?): Boolean =
            size > MAX_IMAGES
    }

    /** 이미 그려 둔 그림. 없으면 null 이고, [load] 로 그린다. */
    fun cached(jar: SealedJar): ImageBitmap? = synchronized(images) { images[jar] }

    /** 한 번에 한 장씩 그린다. 같은 병을 기다리는 칸이 여럿이어도 먼저 그린 한 장을 나눠 쓴다. */
    suspend fun load(context: Context, jar: SealedJar): ImageBitmap = cached(jar) ?: withContext(Dispatchers.Default) {
        drawing.withLock {
            cached(jar) ?: sealedJarImage(context.applicationContext, jar)
                .also { synchronized(images) { images[jar] = it } }
        }
    }
}

private const val LOAD_FACTOR = 0.75f
