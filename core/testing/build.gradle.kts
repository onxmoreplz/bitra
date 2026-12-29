plugins {
    alias(libs.plugins.habittracker.android.library)
}

android {
    namespace = "com.habittracker.bitra.core.testing"
}

dependencies {
    // 테스트 전용 모듈: 각 모듈이 testImplementation으로만 가져간다
    api(projects.core.data)
    api(libs.junit)
    api(libs.kotlinx.coroutines.test)
    // LanguageRule: 캡처 테스트를 붙인 모듈에만 있으면 되므로 컴파일할 때만 쓴다
    compileOnly(libs.robolectric)
}
