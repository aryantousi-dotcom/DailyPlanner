plugins { id("com.android.application") }

android {
    namespace = "ir.dailyplanner.app"
    compileSdk { version = release(37) }
    defaultConfig {
        applicationId = "ir.dailyplanner.app"
        minSdk = 23
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}
