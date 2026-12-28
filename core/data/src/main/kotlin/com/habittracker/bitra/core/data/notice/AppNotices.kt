package com.habittracker.bitra.core.data.notice

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 끝났다는 것을 말로 알려야 하는 일 (2026-12-27 사용자 요청: 로그아웃했으면 했다고 알려야 한다).
 * 한 일의 화면이 닫히거나 다른 화면으로 넘어가 결과가 눈에 보이지 않는 것만 둔다. 문구는 `app` 이 정한다.
 */
sealed interface AppNotice {
    /** 로그인했다. [name] 은 Google 표시 이름, 없으면 null. */
    data class SignedIn(val name: String?) : AppNotice

    data object SignedOut : AppNotice

    /** 로그아웃했고, 아직 백업되지 않은 기록은 이 휴대폰에 보관했다. */
    data object SignedOutKeeping : AppNotice

    /** 사용자가 로그아웃하지 않았는데 로그인이 풀려(계정 삭제·중지 등) 이 휴대폰의 기록을 비웠다 (2026-12-28). */
    data object SessionEnded : AppNotice

    data class JarDeleted(val title: String) : AppNotice

    /** 다 채운 병의 뚜껑을 닫아 보관함에 넣었다. 상세 화면에서는 병이 들려 나가고 새 병이 선다 (2026-12-28). */
    data object JarSealed : AppNotice

    /** 함께 채우던 병에서 나왔다. [ownJar] 면 내 구슬만 담은 병이 새로 생겼다. */
    data class LeftJar(val ownJar: Boolean) : AppNotice
}

/** 앱 전체가 하나를 쓰는 알림 창구. 하던 화면이 사라져도 전해지고, 화면이 없는 동안 온 것은 다시 보일 때까지 기다린다. */
@Singleton
class AppNotices @Inject constructor() {
    private val queue = Channel<AppNotice>(Channel.BUFFERED)

    /** 한 곳(앱의 알림 자리)에서만 받는다. */
    val posted: Flow<AppNotice> = queue.receiveAsFlow()

    fun post(notice: AppNotice) {
        queue.trySend(notice)
    }
}
