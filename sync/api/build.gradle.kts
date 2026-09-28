plugins {
    alias(libs.plugins.android.library)
}

android { namespace = "com.example.miuix.todo.sync.api"; compileSdk = libs.versions.compileSdk.get().toInt() }

dependencies { api(project(":core:model")); api(libs.kotlinx.coroutines) }
