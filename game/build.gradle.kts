// The rules alone. This module depends on nothing but Kotlin itself, and that is on purpose.
plugins {
    alias(libs.plugins.kotlinMultiplatform)
}

kotlin {
    jvm()
    iosArm64()
    iosSimulatorArm64()
    @OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)
    wasmJs { browser() }

    sourceSets {
        commonTest.dependencies { implementation(kotlin("test")) }
    }
}

// Prints how long a frame and a move take. See Benchmark.kt.
tasks.register<JavaExec>("benchmark") {
    group = "verification"
    description = "Measures the speed of the game rules."
    val test = kotlin.jvm().compilations["test"]
    classpath(test.output.allOutputs, test.runtimeDependencyFiles)
    mainClass = "com.cucer.redblocks.game.BenchmarkKt"
}
