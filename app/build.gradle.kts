import org.jetbrains.compose.desktop.application.dsl.TargetFormat

// The shared screens, built for every platform from the same source.
plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidLibrary)
    alias(libs.plugins.compose)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    android {
        namespace = "com.cucer.redblocks.shared"
        compileSdk { version = release(libs.versions.android.sdk.get().toInt()) { minorApiLevel = 1 } }
        minSdk = libs.versions.android.min.get().toInt()
        androidResources.enable = true
    }
    jvm()
    listOf(iosArm64(), iosSimulatorArm64()).forEach {
        it.binaries.framework {
            baseName = "RedBlocks"
            isStatic = true
        }
    }
    @OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)
    wasmJs {
        browser { commonWebpackConfig { outputFileName = "redblocks.js" } }
        binaries.executable()
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":game"))
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.ui)
            implementation(libs.compose.resources)
        }
        jvmMain.dependencies { implementation(compose.desktop.currentOs) }
        jvmTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.compose.ui.test)
        }
    }
}

compose.resources { packageOfResClass = "com.cucer.redblocks.resources" }

compose.desktop.application {
    mainClass = "com.cucer.redblocks.MainKt"
    nativeDistributions {
        targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
        packageName = "Red Blocks"
        packageVersion = "1.0.0"
    }
}
