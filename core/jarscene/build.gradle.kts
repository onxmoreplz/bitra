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
    implementation(libs.androidx.lifecycle.runtime.compose)

    implementation(libs.androidx.compose.animation.core)
    implementation(libs.androidx.compose.ui)
    // 단위·캡처 테스트(Box, 레이아웃 등)가 debug 클래스패스로 쓴다
    debugImplementation(libs.androidx.activity.compose)
    debugImplementation(libs.androidx.compose.material3)
}
