plugins {
    alias(libs.plugins.habittracker.android.library)
    alias(libs.plugins.habittracker.hilt)
}

android {
    namespace = "com.habittracker.bitra.feature.reminder"
}

dependencies {
    implementation(projects.core.data)

    implementation(libs.androidx.core.ktx)

    testImplementation(projects.core.testing)
}
