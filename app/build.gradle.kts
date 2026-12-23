plugins {
    alias(libs.plugins.habittracker.android.application)
    alias(libs.plugins.habittracker.android.application.compose)
    alias(libs.plugins.habittracker.hilt)
    // app/google-services.json 을 읽어 Firebase 설정과 Google 로그인용 웹 클라이언트 ID(R.string.default_web_client_id)를 만든다.
    // 파일은 저장소에 없다. CI 는 .github/ci/google-services.json(가짜 값)을 복사해 빌드한다 (docs/release.md)
    alias(libs.plugins.google.services)
    // 크래시 보고서 (2026-12-21). 켜짐 여부는 이용 통계 스위치와 같다 — docs/rules/analytics.md ANALYTICS-03
    alias(libs.plugins.firebase.crashlytics)
}

android {
    namespace = "com.habittracker.bitra"
    defaultConfig {
        // 스토어 패키지명 (2026-12-01 확정). 코드 패키지(namespace)와 같게 맞췄다
        applicationId = "com.habittracker.bitra"
        // CI 가 실행 번호로 올린다 (Play 는 같은 versionCode 를 다시 받지 않는다). 로컬은 1
        versionCode = providers.environmentVariable("BITRA_VERSION_CODE").orNull?.toInt() ?: 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // 출시 키는 저장소에 두지 않는다. 환경 변수(CI 비밀값 또는 로컬 셸)로만 받는다 (docs/release.md)
    val releaseKeystore = providers.environmentVariable("BITRA_KEYSTORE_FILE").orNull
    signingConfigs {
        if (releaseKeystore != null) {
            create("release") {
                storeFile = file(releaseKeystore)
                storePassword = providers.environmentVariable("BITRA_KEYSTORE_PASSWORD").get()
                keyAlias = providers.environmentVariable("BITRA_KEY_ALIAS").get()
                keyPassword = providers.environmentVariable("BITRA_KEY_PASSWORD").get()
            }
        }
    }

    buildTypes {
        release {
            // R8: 코드 축소·난독화와 안 쓰는 리소스 제거
            isMinifyEnabled = true
            isShrinkResources = true
            // 출시 키가 없으면 debug 키로 서명해, R8 을 켠 빌드를 폰에서 바로 시험할 수 있게 한다 (스토어 업로드용 아님)
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
}

dependencies {
    implementation(projects.core.data)
    implementation(projects.core.designsystem)
    implementation(projects.feature.onboarding)
    implementation(projects.feature.settings)
    implementation(projects.feature.diary)
    implementation(projects.feature.account)
    implementation(projects.feature.archive)
    implementation(projects.feature.photoFrame)
    implementation(projects.feature.calendar)
    implementation(projects.feature.habitList)
    implementation(projects.feature.habitCreate)
    implementation(projects.feature.habitDetail)
    implementation(projects.feature.joinJar)
    implementation(projects.feature.paywall)
    implementation(projects.feature.widget)
    implementation(projects.feature.reminder)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.install.referrer)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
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
