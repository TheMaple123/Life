plugins {
    alias(libs.plugins.android.library)
}

android { namespace = "com.example.miuix.todo.core.model"; compileSdk = libs.versions.compileSdk.get().toInt() }

kotlin { jvmToolchain(21) }
