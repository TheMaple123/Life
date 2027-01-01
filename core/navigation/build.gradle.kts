plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.serialization)
}

android { namespace = "com.example.miuix.todo.core.navigation"; compileSdk = libs.versions.compileSdk.get().toInt() }

dependencies {
    api(libs.miuix.nav)
    api(project(":core:model"))
    implementation(libs.kotlinx.serialization.json)
}
