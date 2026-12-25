package com.habittracker.bitra.feature.habitlist

import com.habittracker.bitra.core.jarscene.settledPile
import kotlinx.coroutines.runBlocking

/**
 * 프리뷰에 나오는 병의 더미를 화면을 띄우기 전에 계산해 둔다 (2026-12-25). 캡처를 찍기 전에 부른다.
 *
 * Compose 테스트의 코루틴은 Unconfined 라, 다른 스레드에서 계산이 끝나면 그 스레드가 화면 상태를 바로 바꾼다.
 * 시계를 돌리는 스레드와 겹치면 병 하나가 로딩 표시인 채로 찍혔다. 앱에서는 메인 스레드로 돌아와 바꾼다.
 */
internal fun warmPiles() = runBlocking {
    LargeJars.forEach { settledPile(it) }
    settledPile(beadCount = 7, capacity = 30)
}

/** 프리뷰의 100알 병에 담긴 구슬 수. */
private val LargeJars = listOf(34, 76, WOOD_PREVIEW_BEADS, WHITE_PREVIEW_BEADS)
