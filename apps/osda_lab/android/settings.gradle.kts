// Proyek Gradle Kotlin DSL murni untuk laboratorium Android OSDA.
// Sengaja tidak memakai plugin Flutter: POC-02/03/04 menguji native Android.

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

plugins {
    // Versi sudah diverifikasi di environment AlmaLinux 9.7 (POC-01).
    id("com.android.application") version "9.3.1" apply false
    id("org.jetbrains.kotlin.android") version "2.4.20" apply false
}

include(":app")
