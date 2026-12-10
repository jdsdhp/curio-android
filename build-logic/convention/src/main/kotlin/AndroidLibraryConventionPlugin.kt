import com.android.build.api.dsl.LibraryExtension
import com.jdsdhp.curio.buildlogic.applyKover
import com.jdsdhp.curio.buildlogic.configureAndroid
import com.jdsdhp.curio.buildlogic.library
import com.jdsdhp.curio.buildlogic.libs
import com.jdsdhp.curio.buildlogic.pluginId
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

/** Android library module. Kotlin support comes from AGP's built-in Kotlin integration. */
class AndroidLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply(libs.pluginId("android-library"))
            applyKover(measuredVariant = "debug")

            extensions.configure<LibraryExtension> {
                configureAndroid(this)
            }

            dependencies {
                add("testImplementation", libs.library("junit4"))
                add("testImplementation", libs.library("kotlin-test-junit"))
            }
        }
    }
}
