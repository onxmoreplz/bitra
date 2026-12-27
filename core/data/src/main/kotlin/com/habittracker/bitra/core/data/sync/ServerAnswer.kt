package com.habittracker.bitra.core.data.sync

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Transaction
import com.google.firebase.firestore.WriteBatch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException

/**
 * 서버의 답을 [millis] 까지만 기다리고, 넘기면 [IOException] 을 던진다 (2026-12-24).
 * Firestore 의 쓰기는 오프라인이면 실패하지 않고 연결될 때까지 기다린다. 화면이 답을 기다리는 일(병 만들기·초대·참여·나가기)에
 * 그대로 쓰면 "만드는 중"에서 영영 멈춘다.
 */
internal suspend fun <T : Any> answeredInTime(millis: Long = SERVER_ANSWER_MILLIS, block: suspend () -> T): T =
    withTimeoutOrNull(millis) { block() } ?: throw IOException("no answer from the server in $millis ms")

/**
 * 서버에 바로 쓴다. 보통의 쓰기는 오프라인이면 줄에 서서 기다리다 나중에 올라가, 실패했다고 알린 병이 뒤늦게 서버에 생긴다.
 * 트랜잭션은 줄에 서지 않고 연결이 없으면 실패한다.
 */
internal suspend fun FirebaseFirestore.writeNow(write: (Transaction) -> Transaction) = answeredInTime {
    runTransaction { write(it) }.await()
    Unit
}

/**
 * 묶음 쓰기를 올린다. 오프라인이면 [commit][WriteBatch.commit] 이 연결될 때까지 끝나지 않으므로 기다리는 시간에 끝을 둔다.
 * 동기화가 잠금을 쥔 채 멈추면 뒤의 동기화와 로그아웃까지 기다리게 된다 (2026-12-27).
 */
internal suspend fun WriteBatch.send() = answeredInTime {
    commit().await()
    Unit
}

/** 보안 규칙이 거절했는지. 연결이 끊긴 것과 달리 다시 해도 같다. */
internal fun Throwable.isRefusal(): Boolean =
    this is FirebaseFirestoreException && code == FirebaseFirestoreException.Code.PERMISSION_DENIED

private const val SERVER_ANSWER_MILLIS = 15_000L
