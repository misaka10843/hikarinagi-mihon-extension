plugins {
    id("com.android.application") version "8.7.3" apply false
    kotlin("android") version "2.1.21" apply false
}

val komgaDirectory = layout.projectDirectory.dir("extensions/komga")
val windows = System.getProperty("os.name").startsWith("Windows")
fun komgaCommand(vararg arguments: String): List<String> =
    (if (windows) listOf("cmd", "/c", "gradlew.bat") else listOf("bash", "./gradlew")) + arguments

val buildKomga by tasks.registering(Exec::class) {
    group = "build"
    description = "Build Komga with its own Gradle toolchain and run release lint."
    workingDir(komgaDirectory)
    commandLine(komgaCommand("-I", "mirrors.init.gradle", ":src:all:komga:assembleRelease", ":src:all:komga:lintRelease"))
}

val verifyKomga by tasks.registering(Exec::class) {
    group = "verification"
    dependsOn(buildKomga)
    workingDir(komgaDirectory)
    commandLine(komgaCommand("-p", "verification", "verifySerializers"))
}

tasks.register("buildAll") {
    group = "build"
    dependsOn(":extensions:hikarinagi:assembleDebug", ":extensions:lizilizi:assembleDebug", buildKomga)
}

tasks.register("checkAll") {
    group = "verification"
    dependsOn(":extensions:hikarinagi:testDebugUnitTest", ":extensions:lizilizi:lintDebug", verifyKomga)
}
