plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "id.osda.lab.osda_lab"

    compileSdk = 36

    defaultConfig {
        applicationId = "id.osda.lab.osda_lab"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "0.1-poc"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions {
        jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17
    }
}

dependencies {
    // Satu-satunya dependency eksternal untuk adapter Nearby Connections (POC-02/03/04).
    implementation("com.google.android.gms:play-services-nearby:19.5.1")

    // Unit test JVM untuk kodek OSP v1 sementara.
    testImplementation("junit:junit:4.13.2")
}
