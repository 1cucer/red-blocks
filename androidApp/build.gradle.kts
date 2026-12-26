plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
}

android {
    namespace = "com.cucer.redblocks"
    compileSdk { version = release(libs.versions.android.sdk.get().toInt()) { minorApiLevel = 1 } }
    defaultConfig {
        applicationId = "com.cucer.redblocks"
        minSdk = libs.versions.android.min.get().toInt()
        targetSdk = libs.versions.android.sdk.get().toInt()
        versionCode = 1
        versionName = "1.0.0"
    }
}

dependencies {
    implementation(project(":app"))
    implementation(libs.activity.compose)
}
