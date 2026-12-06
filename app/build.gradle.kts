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
    val signingPath=System.getenv("SA_KEYSTORE_PATH")
    if(!signingPath.isNullOrBlank()){
        signingConfigs.create("stableTest"){
            storeFile=file(signingPath)
            storePassword=requireNotNull(System.getenv("SA_STORE_PASSWORD"))
            keyAlias=requireNotNull(System.getenv("SA_KEY_ALIAS"))
            keyPassword=requireNotNull(System.getenv("SA_KEY_PASSWORD"))
        }
        buildTypes.getByName("debug").signingConfig=signingConfigs.getByName("stableTest")
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    lint { abortOnError = true }
}
dependencies { testImplementation("junit:junit:4.13.2"); testImplementation("org.json:json:20240303") }
