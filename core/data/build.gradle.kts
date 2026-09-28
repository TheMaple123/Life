plugins {
    alias(libs.plugins.android.library)
}

android { namespace = "com.example.miuix.todo.core.data"; compileSdk = libs.versions.compileSdk.get().toInt() }

dependencies { implementation(project(":core:domain")); implementation(project(":core:model")); implementation(project(":core:database")); implementation(libs.kotlinx.coroutines) }
kotlin { jvmToolchain(21) }
