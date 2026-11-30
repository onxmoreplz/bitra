import com.android.build.api.dsl.LibraryExtension
import com.example.habittracker.buildlogic.configureKotlinAndroid
import com.example.habittracker.buildlogic.enforceModuleDependencyRules
import com.example.habittracker.buildlogic.library
import com.example.habittracker.buildlogic.libs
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
