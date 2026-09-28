plugins {
    alias(libs.plugins.android.library)
}

android { namespace = "com.example.miuix.todo.core.testing"; compileSdk = libs.versions.compileSdk.get().toInt() }

dependencies { api(project(":core:model")); api(project(":core:domain")); implementation(libs.kotlinx.coroutines) }
