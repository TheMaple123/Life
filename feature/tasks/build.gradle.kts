plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.compose.compiler)
}

android { namespace = "com.example.miuix.todo.feature.tasks"; compileSdk = libs.versions.compileSdk.get().toInt(); buildFeatures.compose = true }

dependencies {
    testImplementation(libs.junit)
    implementation(project(":core:model")); implementation(project(":core:domain")); implementation(project(":core:designsystem")); implementation(project(":core:navigation"))
    implementation(platform(libs.androidx.compose.bom)); implementation(libs.androidx.compose.ui); implementation(libs.androidx.compose.foundation); implementation(libs.androidx.compose.material.icons); implementation(libs.androidx.lifecycle.viewmodel.compose); implementation(libs.androidx.lifecycle.runtime.compose); implementation(libs.kotlinx.coroutines); implementation(libs.miuix.ui); implementation(libs.miuix.icons); implementation(libs.miuix.preference)
}
