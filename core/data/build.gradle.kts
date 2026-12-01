plugins {
    alias(libs.plugins.habittracker.android.library)
    alias(libs.plugins.habittracker.hilt)
}

android {
    namespace = "com.habittracker.bitra.core.data"
}

dependencies {
    api(projects.core.domain)
    implementation(projects.core.database)
}
