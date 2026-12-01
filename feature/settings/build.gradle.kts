plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.compose.compiler)
}

android { namespace = "com.example.miuix.todo.feature.settings"; compileSdk = libs.versions.compileSdk.get().toInt(); buildFeatures.compose = true }

dependencies {
    implementation(project(":core:model")); implementation(project(":core:domain")); implementation(project(":core:designsystem")); implementation(project(":core:navigation")); implementation(project(":feature:effect"))
    implementation(platform(libs.androidx.compose.bom)); implementation(libs.androidx.compose.ui); implementation(libs.androidx.compose.foundation); implementation(libs.androidx.compose.material.icons); implementation(libs.androidx.lifecycle.runtime.compose); implementation(libs.kotlinx.coroutines); implementation(libs.miuix.ui); implementation(libs.miuix.preference); implementation(libs.miuix.blur)
}
