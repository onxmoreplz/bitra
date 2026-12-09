package com.habittracker.bitra.core.model

/**
 * 앱 밖으로 나가는 주소들. 한곳에 모아 두고 설정·로그인 시트·계정 삭제 화면이 같이 쓴다.
 *
 * 페이지 원본은 저장소의 site/public/ 이고 Firebase Hosting(bitra-e7025.web.app)에 올린다 (docs/release.md).
 * 도메인을 사면 여기와 Play Console 의 주소를 함께 바꾼다.
 */
object AppLinks {
    private const val SITE = "https://bitra-e7025.web.app"

    const val PRIVACY_POLICY = "$SITE/privacy"
    const val TERMS = "$SITE/terms"

    /** 앱을 열 수 없는 사람이 계정 삭제를 요청하는 웹 페이지 (Google Play 필수). */
    const val ACCOUNT_DELETION = "$SITE/delete"
    const val ACCOUNT_DELETION_LABEL = "bitra-e7025.web.app/delete"

    /** Google Play 의 구독 관리 화면. 해지·결제 수단 변경은 여기서 한다. */
    const val MANAGE_SUBSCRIPTIONS = "https://play.google.com/store/account/subscriptions"

    // 앱 전용 문의 메일. 바꿀 때는 site/public 의 주소도 함께 바꾼다 (docs/release.md)
    const val CONTACT_EMAIL = "bitra.help@gmail.com"

    /** 함께 채우는 병 초대 링크. 앱이 있으면 앱이 열고(앱 링크), 없으면 웹 초대 페이지가 연다. */
    fun invite(code: String): String = "$SITE/j/$code"
}
