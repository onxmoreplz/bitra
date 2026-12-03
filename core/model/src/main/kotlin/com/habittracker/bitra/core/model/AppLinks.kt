package com.habittracker.bitra.core.model

/**
 * 앱 밖으로 나가는 주소들. 한곳에 모아 두고 설정·로그인 시트·계정 삭제 화면이 같이 쓴다.
 *
 * 주의: 주소와 메일은 시안에 적힌 값이고 아직 실제로 준비되지 않았다 (도메인·페이지·메일함).
 * 출시 전에 실제 주소로 바꾼다 (docs/release.md).
 */
object AppLinks {
    const val PRIVACY_POLICY = "https://bitra.app/privacy"
    const val TERMS = "https://bitra.app/terms"

    /** 앱을 열 수 없는 사람이 계정 삭제를 요청하는 웹 페이지 (Google Play 필수). */
    const val ACCOUNT_DELETION = "https://bitra.app/delete"
    const val ACCOUNT_DELETION_LABEL = "bitra.app/delete"
    const val CONTACT_EMAIL = "hello@bitra.app"
}
