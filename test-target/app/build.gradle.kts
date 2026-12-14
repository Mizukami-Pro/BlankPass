plugins {
    id("com.android.application")
}

android {
    namespace = "com.blankpass.testtarget"
    compileSdk = 37
    compileSdkMinor = 2

    defaultConfig {
        applicationId = "com.blankpass.testtarget"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
}