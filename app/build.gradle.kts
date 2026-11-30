plugins {
    alias(libs.plugins.habittracker.android.application)
    alias(libs.plugins.habittracker.android.application.compose)
    alias(libs.plugins.habittracker.hilt)
}

android {
    namespace = "com.example.habittracker"
    defaultConfig {
        applicationId = "com.example.habittracker"
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
}

dependencies {
    implementation(projects.core.designsystem)
    // 물리 엔진 확인용 Bead Lab 화면(debug 소스셋)에서만 사용. 실제 화면에 연결되면 implementation으로 옮긴다.
    debugImplementation(projects.core.physics)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.material3)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
