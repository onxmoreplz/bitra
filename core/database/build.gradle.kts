plugins {
    alias(libs.plugins.habittracker.android.library)
    alias(libs.plugins.habittracker.hilt)
}

android {
    namespace = "com.habittracker.bitra.core.database"
    // MigrationTest 가 Robolectric 위에서 실제 SQLite 로 옛 버전 DB를 만든다
    testOptions.unitTests.isIncludeAndroidResources = true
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

    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.kotlinx.coroutines.test)
}
