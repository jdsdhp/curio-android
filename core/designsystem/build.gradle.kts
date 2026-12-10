plugins {
    alias(libs.plugins.curio.android.library)
    alias(libs.plugins.curio.android.compose)
}

android {
    namespace = "com.jdsdhp.curio.core.designsystem"
}

dependencies {
    api(libs.compose.foundation)
    api(libs.compose.material3)
    api(libs.compose.ui)
}
