import com.android.build.api.dsl.ApplicationExtension
import com.habittracker.bitra.buildlogic.BuildConfigValues
import com.habittracker.bitra.buildlogic.configureKotlinAndroid
import com.habittracker.bitra.buildlogic.enforceModuleDependencyRules
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.android.application")
            pluginManager.apply("org.jetbrains.kotlin.android")
            enforceModuleDependencyRules()

            extensions.configure<ApplicationExtension> {
                configureKotlinAndroid(this)
                defaultConfig.targetSdk = BuildConfigValues.TARGET_SDK
            }
        }
    }
}
