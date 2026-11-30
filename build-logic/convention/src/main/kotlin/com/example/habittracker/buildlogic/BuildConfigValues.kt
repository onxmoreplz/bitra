package com.example.habittracker.buildlogic

import org.gradle.api.JavaVersion
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

/** 모든 모듈이 공유하는 빌드 상수. 모듈마다 숫자를 따로 적지 않기 위해 한 곳에 둔다. */
object BuildConfigValues {
    const val COMPILE_SDK = 36
    const val TARGET_SDK = 36
    const val MIN_SDK = 26
    val JAVA_VERSION: JavaVersion = JavaVersion.VERSION_11
    val JVM_TARGET: JvmTarget = JvmTarget.JVM_11
}
