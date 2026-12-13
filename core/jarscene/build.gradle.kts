plugins {
    alias(libs.plugins.habittracker.android.library)
    alias(libs.plugins.habittracker.android.library.compose)
    alias(libs.plugins.habittracker.android.screenshot)
}

android {
    namespace = "com.habittracker.bitra.core.jarscene"
}

dependencies {
    api(projects.core.model)
    implementation(projects.core.physics)
    // Kotlin 메타데이터가 없는 Java/JNI 라이브러리라 Kotlin 2.0.21에서도 쓸 수 있다 (WF-03)
    implementation(libs.filament.android)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.filament.utils)

    implementation(libs.androidx.compose.ui)
    // 단위·캡처 테스트(Box, 레이아웃 등)가 debug 클래스패스로 쓴다
    debugImplementation(libs.androidx.activity.compose)
    debugImplementation(libs.androidx.compose.material3)
}
