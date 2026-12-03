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
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
}
