plugins {
    alias(libs.plugins.android.library)
}

android { namespace = "com.example.miuix.todo.core.notifications"; compileSdk = libs.versions.compileSdk.get().toInt() }

dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:domain"))
    implementation(libs.androidx.core)
    implementation(libs.kotlinx.coroutines)
}
