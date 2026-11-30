package com.example.habittracker.buildlogic

import com.android.build.api.dsl.CommonExtension
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.KotlinAndroidProjectExtension

/** Android 모듈(app, library) 공통 설정: SDK 버전, Java/Kotlin 타깃. */
internal fun Project.configureKotlinAndroid(commonExtension: CommonExtension<*, *, *, *, *, *>) {
    commonExtension.apply {
        compileSdk = BuildConfigValues.COMPILE_SDK

        defaultConfig {
            minSdk = BuildConfigValues.MIN_SDK
        }

        compileOptions {
            sourceCompatibility = BuildConfigValues.JAVA_VERSION
            targetCompatibility = BuildConfigValues.JAVA_VERSION
        }
    }

    extensions.configure<KotlinAndroidProjectExtension> {
        compilerOptions {
            jvmTarget.set(BuildConfigValues.JVM_TARGET)
        }
    }
}
