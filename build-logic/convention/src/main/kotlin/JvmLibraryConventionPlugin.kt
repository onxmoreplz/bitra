import com.habittracker.bitra.buildlogic.configureKotlinJvm
import com.habittracker.bitra.buildlogic.enforceModuleDependencyRules
import com.habittracker.bitra.buildlogic.library
import com.habittracker.bitra.buildlogic.libs
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.tasks.testing.Test
import org.gradle.api.tasks.testing.logging.TestExceptionFormat
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.withType

/**
 * Android에 의존하지 않는 순수 Kotlin 모듈.
 * Android 클래스가 classpath에 없으므로 android.* / androidx.* import는 컴파일 오류가 된다 (ARCH-02).
 */
class JvmLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("org.jetbrains.kotlin.jvm")
            // `api` 설정을 쓰기 위해 필요하다 (도메인이 모델 타입을 노출하는 경우)
            pluginManager.apply("java-library")
            configureKotlinJvm()
            enforceModuleDependencyRules()

            dependencies {
                add("testImplementation", libs.library("junit"))
            }

            // 실패한 단언의 메시지(실제 값)를 CI 로그에 남긴다. 기본(짧은 형식)은 "AssertionError at 파일:줄" 만 보여
            // 물리 테스트처럼 값을 봐야 고칠 수 있는 실패를 CI 로그만으로 알 수 없었다 (2026-12-16)
            tasks.withType<Test>().configureEach {
                testLogging {
                    exceptionFormat = TestExceptionFormat.FULL
                    events("failed")
                }
            }

            // 품질 게이트는 `testDebugUnitTest` 로 모든 모듈의 단위 테스트를 돌린다.
            // JVM 모듈에는 `test` 만 있으므로 같은 이름의 별칭을 두어 게이트에서 빠지지 않게 한다.
            tasks.register("testDebugUnitTest") {
                group = "verification"
                description = "Alias of `test` so the quality gate runs JVM module tests too."
                dependsOn("test")
            }
        }
    }
}
