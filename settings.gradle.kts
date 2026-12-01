import org.gradle.api.initialization.resolve.RepositoriesMode

pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "MiuixTodo"

include(":app")
include(":core:model")
include(":core:domain")
include(":core:database")
include(":core:data")
include(":core:designsystem")
include(":core:navigation")
include(":core:notifications")
include(":core:testing")
include(":feature:home")
include(":feature:tasks")
include(":feature:calendar")
include(":feature:task-editor")
include(":feature:settings")
include(":feature:stats")
include(":feature:habits")
include(":feature:other")
include(":feature:effect")
include(":sync:api")
