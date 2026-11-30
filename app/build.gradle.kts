plugins {
    id("com.android.application")
}

android {
    namespace = "dev.hztoggle"
    compileSdk = 37

    defaultConfig {
        applicationId = "dev.hztoggle"
        minSdk = 34
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    // The resolution switch calls IWindowManager.setForcedDisplaySize, a hidden API that Android
    // blocks for apps targeting SDK 28+. This library lifts that restriction for this app.
    implementation("org.lsposed.hiddenapibypass:hiddenapibypass:6.1")
}
