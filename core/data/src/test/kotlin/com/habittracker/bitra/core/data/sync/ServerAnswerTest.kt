package com.habittracker.bitra.core.data.sync

import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class ServerAnswerTest {

    @Test
    fun anAnswerInTimeIsPassedOn() = runTest {
        assertEquals("ok", answeredInTime { "ok" })
    }

    /** 오프라인에서 끝나지 않는 쓰기가 실패로 돌아온다. 취소가 아니라서 [attempt] 가 값으로 받는다. */
    @Test
    fun aWriteThatNeverAnswersFails() = runTest {
        val result = attempt { answeredInTime<Unit> { awaitCancellation() } }
        assertTrue(result.exceptionOrNull() is IOException)
    }
}
