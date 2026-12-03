import com.android.build.api.dsl.LibraryExtension
import com.habittracker.bitra.buildlogic.library
import com.habittracker.bitra.buildlogic.libs
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

/**
 * 화면 캡처 테스트 (Roborazzi + Robolectric). 테스트가 그린 화면을 `src/test/screenshots/` 의 기준 이미지와 비교한다.
 *
 * - `./gradlew recordRoborazziDebug` : 기준 이미지를 새로 찍는다 (화면을 일부러 바꿨을 때)
 * - `./gradlew verifyRoborazziDebug` : 기준과 다르면 실패한다 (CI)
 * - 평소 `testDebugUnitTest` 에서는 그리기만 하고 비교하지 않는다
 */
class AndroidScreenshotConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("io.github.takahirom.roborazzi")
            extensions.configure<LibraryExtension> {
                testOptions.unitTests.isIncludeAndroidResources = true
            }
            dependencies {
                add("testImplementation", platform(libs.library("androidx-compose-bom")))
                add("testImplementation", libs.library("robolectric"))
                add("testImplementation", libs.library("roborazzi"))
                add("testImplementation", libs.library("roborazzi-compose"))
                add("testImplementation", libs.library("androidx-compose-ui-test-junit4"))
                add("debugImplementation", libs.library("androidx-compose-ui-test-manifest"))
            }
        }
    }
}
