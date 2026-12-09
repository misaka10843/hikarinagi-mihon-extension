pluginManagement {
    repositories { google(); mavenCentral(); gradlePluginPortal() }
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io") { content { includeGroup("com.github.keiyoushi") } }
        maven("https://jitpack.io") { content { includeGroup("com.github.tachiyomiorg") } }
    }
}

rootProject.name = "hikarinagi-mihon-extension"
include(":extensions:hikarinagi", ":extensions:lizilizi")
