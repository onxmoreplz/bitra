import com.android.build.api.dsl.LibraryExtension
import com.habittracker.bitra.buildlogic.configureKotlinAndroid
import com.habittracker.bitra.buildlogic.enforceModuleDependencyRules
import com.habittracker.bitra.buildlogic.library
import com.habittracker.bitra.buildlogic.libs
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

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
        }
    }
}
