plugins {
    alias(libs.plugins.habittracker.android.library)
    alias(libs.plugins.habittracker.android.library.compose)
    alias(libs.plugins.habittracker.android.screenshot)
}

android {
    namespace = "com.habittracker.bitra.core.designsystem"
}

dependencies {
    api(projects.core.model)
    // 빈 병 그림의 윤곽을 3D 병과 같은 물방울 프로필(JarShape)로 그린다
    implementation(projects.core.physics)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.compose.material3)
    // 알림 권한 요청 (NotificationPermissionGate)
    implementation(libs.androidx.activity.compose)
}
