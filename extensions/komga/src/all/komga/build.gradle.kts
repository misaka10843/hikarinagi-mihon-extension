import io.github.keiyoushi.gradle.api.ContentWarning

plugins {
    alias(kei.plugins.extension)
}

keiyoushi {
    name = "Komga"
    val releaseVersion = providers.gradleProperty("extensionVersion").orElse("1.6.78").get()
    versionCode = Regex("""1\.6\.([1-9][0-9]{0,8})""").matchEntire(releaseVersion)
        ?.groupValues?.get(1)?.toInt() ?: error("extensionVersion must be 1.6.N")
    contentWarning = ContentWarning.SAFE

    source {
        name = "Komga"
        lang = "all"
        baseUrl = "https://127.0.0.1:25600"
        id = 4508733312114627536L
    }
    source {
        name = "Komga (2)"
        lang = "all"
        baseUrl = "https://127.0.0.1:25600"
        id = 8074481155021144106L
    }
    source {
        name = "Komga (3)"
        lang = "all"
        baseUrl = "https://127.0.0.1:25600"
        id = 5132811728275817394L
    }
}

dependencies {
    implementation("org.apache.commons:commons-text:1.11.0")
}

configurations.configureEach {
    resolutionStrategy.eachDependency {
        // Generate DefaultImpls calls instead of interface-super calls for Suwayomi's DEX converter.
        if (requested.group == "org.jetbrains.kotlinx" && requested.name.startsWith("kotlinx-serialization-")) {
            useVersion("1.7.3")
        }
    }
}
