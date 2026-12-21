plugins {
    id("com.android.application") version "8.5.2" apply false
    id("org.jetbrains.kotlin.android") version "1.9.24" apply false
}

// Cho phép retry khi bị 429
tasks.withType<org.gradle.api.tasks.TaskAction>().configureEach {
    // nothing - placeholder
}
