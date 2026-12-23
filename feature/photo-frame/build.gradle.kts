plugins {
    alias(libs.plugins.habittracker.android.library)
    alias(libs.plugins.habittracker.android.library.compose)
    alias(libs.plugins.habittracker.hilt)
    alias(libs.plugins.habittracker.android.screenshot)
}

android {
    namespace = "com.habittracker.bitra.feature.photoframe"
}

dependencies {
    implementation(projects.core.data)
    implementation(projects.core.designsystem)

    implementation(libs.androidx.compose.material3)
    // 시스템 사진 선택 창 (사진 권한이 필요 없다)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.hilt.navigation.compose)

    testImplementation(projects.core.testing)
}
