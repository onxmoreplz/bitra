plugins {
    alias(libs.plugins.habittracker.android.library)
    alias(libs.plugins.habittracker.hilt)
}

android {
    namespace = "com.example.habittracker.core.database"
}

ksp {
    // 스키마 변경 이력을 저장소에 남겨 마이그레이션을 검토할 수 있게 한다
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    api(projects.core.model)

    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
}
