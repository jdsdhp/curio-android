import com.android.build.api.dsl.CommonExtension
import com.jdsdhp.curio.buildlogic.library
import com.jdsdhp.curio.buildlogic.libs
import com.jdsdhp.curio.buildlogic.pluginId
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.getByType

/** Enables Jetpack Compose on an Android module that already applies an Android convention plugin. */
class AndroidComposeConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply(libs.pluginId("kotlin-compose"))

            extensions.getByType<CommonExtension>().buildFeatures.compose = true

            dependencies {
                val bom = platform(libs.library("compose-bom"))
                add("implementation", bom)
                add("implementation", libs.library("compose-ui-tooling-preview"))
                add("debugImplementation", libs.library("compose-ui-tooling"))
                add("testImplementation", bom)
                add("androidTestImplementation", bom)
            }
        }
    }
}
