package com.habittracker.bitra.core.data.sync

import kotlin.coroutines.cancellation.CancellationException

/**
 * 서버 작업의 실패를 값으로 받는다. Firebase 는 실패 종류(네트워크, 권한, 서버)마다 다른 예외를 던져서
 * 하나하나 잡는 대신 결과로 바꾼다. 코루틴 취소는 실패가 아니므로 그대로 다시 던진다.
 */
internal inline fun <T> attempt(block: () -> T): Result<T> =
    runCatching(block).onFailure { if (it is CancellationException) throw it }
