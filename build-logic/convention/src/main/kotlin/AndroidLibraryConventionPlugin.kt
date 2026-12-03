import com.android.build.api.dsl.LibraryExtension
import com.habittracker.bitra.buildlogic.configureKotlinAndroid
import com.habittracker.bitra.buildlogic.enforceModuleDependencyRules
import com.habittracker.bitra.buildlogic.library
import com.habittracker.bitra.buildlogic.libs
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.withType

class AndroidLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.android.library")
            pluginManager.apply("org.jetbrains.kotlin.android")
            enforceModuleDependencyRules()

            extensions.configure<LibraryExtension> {
                configureKotlinAndroid(this)
                defaultConfig.testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
            }

            dependencies {
                add("testImplementation", libs.library("junit"))
            }

            // Robolectric 은 테스트 중에 안드로이드 런타임 jar 를 직접 받는다. 기본 주소(repo1.maven.org)가
            // CI에서 연결 오류를 내서(2026-12-03), Gradle 이 의존성을 받는 주소와 같은 곳에서 받게 한다
            tasks.withType<Test>().configureEach {
                systemProperty("robolectric.dependency.repo.url", "https://repo.maven.apache.org/maven2")
                systemProperty("robolectric.dependency.repo.id", "central")
            }
        }
    }
}
