import com.example.habittracker.buildlogic.configureKotlinJvm
import com.example.habittracker.buildlogic.enforceModuleDependencyRules
import com.example.habittracker.buildlogic.library
import com.example.habittracker.buildlogic.libs
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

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
