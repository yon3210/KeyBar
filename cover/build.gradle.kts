// 外部ライブラリは、仮想キーボードの作成に必要な Shizuku だけを使う
plugins { id("com.android.application") }

android {
    namespace = "dev.keybar.cover"
    compileSdk = 37
    defaultConfig {
        applicationId = "dev.keybar.cover"
        minSdk = 33   // Accessibility Service 用の入力 API が Android 13 から
        targetSdk = 37
        versionCode = 12
        versionName = "1.0.1"
    }
    buildFeatures { aidl = true }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
}

dependencies {
    implementation(project(":core"))
    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")
}
