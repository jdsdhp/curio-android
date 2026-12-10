import com.jdsdhp.curio.buildlogic.library
import com.jdsdhp.curio.buildlogic.libs
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

/**
 * Koin dependency injection. Adds the Koin BOM, so modules declare Koin artifacts without a
 * version, and the core DSL used to write a module's definitions (`module { ... }`).
 */
class KoinConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            dependencies {
                val bom = platform(libs.library("koin-bom"))
                add("implementation", bom)
                add("implementation", libs.library("koin-core"))
                add("testImplementation", bom)
            }
        }
    }
}
