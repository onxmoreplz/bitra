package com.habittracker.bitra.feature.archive

import androidx.compose.runtime.Immutable
import com.habittracker.bitra.core.model.DiaryHalf

/** 선반에 꽂힌 한 자리: 지난 다이어리([book])와 그 옆의 빈 책([blank], 1부터). 하나만 있을 수도 있다. */
@Immutable
internal data class ShelfBook(val book: DiaryHalf?, val blank: Int?)

/**
 * 선반의 [room] 을 책으로 채운다. 다이어리는 왼쪽부터 오래된 권 순이고, 몇 권 없을 때는 사이사이와 남는 자리에 해가 없는
 * 빈 책을 꽂는다. 앞으로 채워질 책이라 반년마다 하나씩 다이어리로 바뀐다. 다이어리로 꽉 차면 빈 책은 없다.
 */
internal fun shelfBooks(diaries: List<DiaryHalf>, room: Float): List<ShelfBook> {
    val books = mutableListOf<ShelfBook>()
    var left = room - diaries.size * DIARY_WIDTH - LEANING_WIDTH
    var next = 0
    fun blank(): Int? {
        val index = next % (BLANK_WIDTHS.size - 1)
        if (left < BLANK_WIDTHS[index]) return null
        left -= BLANK_WIDTHS[index]
        next++
        return index + 1
    }
    diaries.forEach { books += ShelfBook(book = it, blank = blank()) }
    generateSequence { blank() }.forEach { books += ShelfBook(book = null, blank = it) }
    if (left >= 0) books += ShelfBook(book = null, blank = BLANK_WIDTHS.size)
    return books
}

/** 빈 책이 차지하는 폭: 책의 두께에 틈을 더한 값. 마지막은 기댄 책이다. */
internal val BLANK_WIDTHS = floatArrayOf(11.6f, 12.1f, 11.6f, 11.1f, 12.6f, 11.1f, 11f)
internal const val LEANING_WIDTH = 20f

/** 다이어리 한 권의 폭. */
internal const val DIARY_WIDTH = 13.4f
