package com.example.habittracker.buildlogic

import org.gradle.api.Project
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension

/** 순수 Kotlin(JVM) 모듈 공통 설정: Java/Kotlin 타깃을 Android 모듈과 맞춘다. */
internal fun Project.configureKotlinJvm() {
    extensions.configure<JavaPluginExtension> {
        sourceCompatibility = BuildConfigValues.JAVA_VERSION
        targetCompatibility = BuildConfigValues.JAVA_VERSION
    }

    extensions.configure<KotlinJvmProjectExtension> {
        compilerOptions {
            jvmTarget.set(BuildConfigValues.JVM_TARGET)
        }
    }
}
