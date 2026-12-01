plugins {
    alias(libs.plugins.habittracker.android.library)
    alias(libs.plugins.habittracker.hilt)
}

android {
    namespace = "com.example.habittracker.core.data"
}

dependencies {
    api(projects.core.domain)
    implementation(projects.core.database)
}
