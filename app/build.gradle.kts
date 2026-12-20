plugins { id("com.android.application") }

val releaseStoreFile = providers.gradleProperty("DAILYPLANNER_STORE_FILE").orNull
val releaseStorePassword = providers.gradleProperty("DAILYPLANNER_STORE_PASSWORD").orNull
val releaseKeyAlias = providers.gradleProperty("DAILYPLANNER_KEY_ALIAS").orNull
val releaseKeyPassword = providers.gradleProperty("DAILYPLANNER_KEY_PASSWORD").orNull
val hasReleaseSigning = listOf(releaseStoreFile, releaseStorePassword, releaseKeyAlias, releaseKeyPassword).all { !it.isNullOrBlank() }

android {
    namespace = "ir.dailyplanner.app"
    compileSdk { version = release(37) }
    defaultConfig {
        applicationId = "ir.dailyplanner.app"
        minSdk = 23
        targetSdk = 36
        versionCode = 11
        versionName = "2.0"
    }
    signingConfigs {
        create("release") {
            if (hasReleaseSigning) {
                storeFile = file(releaseStoreFile!!)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }
    buildTypes {
        getByName("release") {
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}
