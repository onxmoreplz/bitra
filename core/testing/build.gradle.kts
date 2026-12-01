plugins {
    alias(libs.plugins.habittracker.android.library)
}

android {
    namespace = "com.example.habittracker.core.testing"
}

dependencies {
    // 테스트 전용 모듈: 각 모듈이 testImplementation으로만 가져간다
    api(projects.core.data)
    api(libs.junit)
    api(libs.kotlinx.coroutines.test)
}
