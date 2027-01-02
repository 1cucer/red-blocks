rootProject.name = "red-blocks"

pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}

// Rules, shared screens, Android shell. The iOS shell is an Xcode project in iosApp.
include(":game", ":app", ":androidApp")
