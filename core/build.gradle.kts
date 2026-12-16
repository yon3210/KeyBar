// KeyBar と KeyBar Cover の共通部分。外部ライブラリは使わない
plugins { id("com.android.library") }

android {
    namespace = "dev.keybar.core"
    compileSdk = 37
    defaultConfig { minSdk = 29 }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
}
