plugins { id("com.android.application") }

android {
    namespace = "dev.keybar"
    compileSdk = 37
    defaultConfig {
        applicationId = "dev.keybar"
        minSdk = 29
        targetSdk = 37
        versionCode = 18
        versionName = "1.1.1"
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
}

dependencies { implementation(project(":core")) }
