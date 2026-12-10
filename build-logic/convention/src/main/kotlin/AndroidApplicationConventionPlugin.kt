import com.android.build.api.dsl.ApplicationExtension
import com.jdsdhp.curio.buildlogic.applyKover
import com.jdsdhp.curio.buildlogic.configureAndroid
import com.jdsdhp.curio.buildlogic.library
import com.jdsdhp.curio.buildlogic.libs
import com.jdsdhp.curio.buildlogic.pluginId
import com.jdsdhp.curio.buildlogic.version
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

/** Android application module. Kotlin support comes from AGP's built-in Kotlin integration. */
class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply(libs.pluginId("android-application"))
            applyKover(measuredVariant = "debug")

            extensions.configure<ApplicationExtension> {
                configureAndroid(this)
                defaultConfig.targetSdk = libs.version("targetSdk").toInt()
                buildTypes.getByName("debug") {
                    isPseudoLocalesEnabled = true
                }
                buildTypes.getByName("release") {
                    isMinifyEnabled = true
                    isShrinkResources = true
                    proguardFiles(
                        getDefaultProguardFile("proguard-android-optimize.txt"),
                        "proguard-rules.pro",
                    )
                }
            }

            dependencies {
                add("testImplementation", libs.library("kotlin-test-junit"))
            }
        }
    }
}
