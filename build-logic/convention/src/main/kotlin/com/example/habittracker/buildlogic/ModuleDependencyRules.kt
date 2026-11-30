package com.example.habittracker.buildlogic

import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.artifacts.ProjectDependency

/**
 * ARCH-01: 모듈 의존 방향은 feature → core 단방향이다.
 * 규칙 판정은 Gradle과 무관한 순수 함수로 두어 단위 테스트로 검증한다.
 */
object ModuleDependencyRules {

    /** [from] 모듈이 [to] 모듈에 의존하는 것이 규칙 위반이면 이유를, 아니면 null을 돌려준다. */
    fun violation(from: String, to: String): String? = when {
        from == to -> null
        to == APP -> "[ARCH-01] $from must not depend on $APP"
        from.isCore() && to.isFeature() ->
            "[ARCH-01] core module $from must not depend on feature module $to"
        from.isFeature() && to.isFeature() ->
            "[ARCH-01] feature module $from must not depend on another feature module $to " +
                "(compose features in $APP instead)"
        else -> null
    }

    private fun String.isCore() = startsWith(":core:")

    private fun String.isFeature() = startsWith(":feature:")

    private const val APP = ":app"
}

/** 모듈 설정이 끝난 뒤 프로젝트 의존성을 검사하고, 위반이 있으면 빌드를 실패시킨다. */
internal fun Project.enforceModuleDependencyRules() {
    afterEvaluate {
        val violations = configurations
            .flatMap { configuration ->
                configuration.dependencies.withType(ProjectDependency::class.java).mapNotNull { dependency ->
                    ModuleDependencyRules.violation(from = path, to = dependency.path)
                }
            }
            .distinct()
        if (violations.isNotEmpty()) {
            throw GradleException(violations.joinToString(separator = "\n"))
        }
    }
}
