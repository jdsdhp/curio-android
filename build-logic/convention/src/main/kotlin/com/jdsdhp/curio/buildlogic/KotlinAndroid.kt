package com.jdsdhp.curio.buildlogic

import com.android.build.api.dsl.CommonExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Project
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.api.tasks.compile.JavaCompile
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile

/** Settings shared by every Android module (application and library). */
internal fun Project.configureAndroid(extension: CommonExtension) {
    val javaVersion = JavaVersion.toVersion(libs.version("jvmTarget"))
    extension.apply {
        compileSdk {
            version = release(libs.version("compileSdk").toInt()) {
                minorApiLevel = libs.version("compileSdkMinor").toInt()
            }
        }
        defaultConfig.apply {
            minSdk = libs.version("minSdk").toInt()
        }
        compileOptions.apply {
            sourceCompatibility = javaVersion
            targetCompatibility = javaVersion
        }
        lint.apply {
            abortOnError = true
            warningsAsErrors = true
            checkDependencies = false
            lintConfig = rootProject.file("lint.xml")
        }
    }
    configureKotlin()
}

/** Settings shared by every pure Kotlin/JVM module. */
internal fun Project.configureKotlinJvm() {
    val javaVersion = JavaVersion.toVersion(libs.version("jvmTarget"))
    extensions.configure<JavaPluginExtension> {
        sourceCompatibility = javaVersion
        targetCompatibility = javaVersion
    }
    // Compile against the target JDK API even when Gradle runs on a newer JDK.
    tasks.withType<JavaCompile>().configureEach {
        options.release.set(javaVersion.majorVersion.toInt())
    }
    tasks.withType<KotlinJvmCompile>().configureEach {
        compilerOptions.freeCompilerArgs.add("-Xjdk-release=${javaVersion.majorVersion}")
    }
    configureKotlin()
}

private fun Project.configureKotlin() {
    val jvmTarget = JvmTarget.fromTarget(libs.version("jvmTarget"))
    tasks.withType<KotlinJvmCompile>().configureEach {
        compilerOptions {
            this.jvmTarget.set(jvmTarget)
            allWarningsAsErrors.set(true)
        }
    }
}
