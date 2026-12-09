plugins {
    id("com.android.application")
    kotlin("android")
}

val releaseVersion = providers.gradleProperty("extensionVersion").orElse("1.4.1").get()
val releaseCode = Regex("""1\.4\.([1-9][0-9]{0,8})""").matchEntire(releaseVersion)
    ?.groupValues?.get(1)?.toInt() ?: error("extensionVersion 必须是 1.4.N，N 为正整数")
val releaseKeystore = providers.environmentVariable("APK_KEYSTORE_PATH").orNull

android {
    namespace = "eu.kanade.tachiyomi.extension.zh.lizilizi"
    compileSdk = 35

    defaultConfig {
        applicationId = namespace
        minSdk = 23
        targetSdk = 34
        versionCode = releaseCode
        versionName = releaseVersion
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }

    dependenciesInfo {
        includeInApk = false
    }
    if (releaseKeystore != null) {
        signingConfigs.create("releaseKey") {
            storeFile = file(releaseKeystore)
            storePassword = providers.environmentVariable("APK_STORE_PASSWORD").get()
            keyAlias = providers.environmentVariable("APK_KEY_ALIAS").get()
            keyPassword = providers.environmentVariable("APK_KEY_PASSWORD").get()
        }
        buildTypes.getByName("release").signingConfig = signingConfigs.getByName("releaseKey")
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_1_8)
    }
}

dependencies {
    compileOnly("com.github.tachiyomiorg:extensions-lib:1.4.4")
    compileOnly("com.squareup.okhttp3:okhttp:4.12.0")
    compileOnly("androidx.preference:preference:1.2.1")
    compileOnly("uy.kohesive.injekt:injekt-core:1.16.1")
    compileOnly("io.reactivex:rxjava:1.3.8")
}
