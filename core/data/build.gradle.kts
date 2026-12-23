plugins {
    alias(libs.plugins.habittracker.android.library)
    alias(libs.plugins.habittracker.hilt)
}

android {
    namespace = "com.habittracker.bitra.core.data"
    // FramePhotoRepositoryTest 가 Robolectric 위에서 실제 그림을 줄이고 자른다
    testOptions.unitTests.isIncludeAndroidResources = true
}

dependencies {
    api(projects.core.domain)
    implementation(projects.core.database)

    implementation(platform(libs.firebase.bom))
    // 이용 통계 (2026-12-15). 이벤트는 닫힌 타입(AnalyticsEvent)이고 숫자만 보낸다 — docs/rules/analytics.md
    implementation(libs.firebase.analytics)
    // 크래시 보고서 (2026-12-21). 사용자 식별값·사용자 정의 키는 넣지 않는다 (ANALYTICS-03)
    implementation(libs.firebase.crashlytics)
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    // 구독 서버 확인(verifySubscription)을 부른다. billing-ktx 처럼 ktx 가 아닌 Java 본체를 쓴다 (WF-03)
    implementation(libs.firebase.functions)
    implementation(libs.kotlinx.coroutines.play.services)
    // 함께 채우는 병의 실시간 받기를 앱이 화면에 있을 때만 켠다 (SharedJarWatcher)
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.billing)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services)
    implementation(libs.googleid)
    // 사진을 찍은 방향대로 세운다 (액자 사진)
    implementation(libs.androidx.exifinterface)

    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.kotlinx.coroutines.test)
}
