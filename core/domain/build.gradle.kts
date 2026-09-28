plugins {
    alias(libs.plugins.android.library)
}

android { namespace = "com.example.miuix.todo.core.domain"; compileSdk = libs.versions.compileSdk.get().toInt() }

dependencies {
    implementation(project(":core:model"))
    implementation(libs.kotlinx.coroutines)
    testImplementation(libs.junit)
}
kotlin { jvmToolchain(21) }
