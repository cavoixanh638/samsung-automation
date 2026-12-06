plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "vn.samsungautomation"
    compileSdk = 35
    defaultConfig {
        applicationId = "vn.samsungautomation"
        minSdk = 26
        targetSdk = 34
        versionCode = 5
        versionName = "0.3.0-alpha3"
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    lint { abortOnError = true }
}
dependencies { testImplementation("junit:junit:4.13.2") }
