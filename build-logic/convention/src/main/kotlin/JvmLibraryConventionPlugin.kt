import com.jdsdhp.curio.buildlogic.applyKover
import com.jdsdhp.curio.buildlogic.configureKotlinJvm
import com.jdsdhp.curio.buildlogic.library
import com.jdsdhp.curio.buildlogic.libs
import com.jdsdhp.curio.buildlogic.pluginId
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

/** Pure Kotlin/JVM library module, with no dependency on the Android framework. */
class JvmLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply(libs.pluginId("kotlin-jvm"))
            applyKover(measuredVariant = "jvm")
            configureKotlinJvm()

            dependencies {
                add("testImplementation", libs.library("junit4"))
                add("testImplementation", libs.library("kotlin-test-junit"))
            }
        }
    }
}
