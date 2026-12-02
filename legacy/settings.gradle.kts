pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
        maven("https://maven.fabricmc.net/") { name = "Fabric" }
        maven("https://maven.legacyfabric.net/") { name = "Legacy Fabric" }
        maven("https://maven.kikugie.dev/releases") { name = "KikuGie Releases" }
        maven("https://maven.kikugie.dev/snapshots") { name = "KikuGie Snapshots" }
    }
}

plugins {
    // One codebase for both old versions: https://stonecutter.kikugie.dev
    id("dev.kikugie.stonecutter") version "0.10"
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

// Loom 1.16 (the newest Legacy Fabric supports) keeps big caches with long paths in <root project>/.gradle and
// <project>/.gradle (it ignores --project-cache-dir), which must not land in this folder: it is synced by OneDrive,
// and OneDrive fails on Loom's long paths. So the Gradle root project and the two version projects live in
// ~/.keyz-legacy-projects; this folder is the Stonecutter project ":keyz" (its src/, build.gradle.kts and
// stonecutter.gradle.kts are used from here). Tasks: :keyz:1.12.2:build etc. Run Gradle only via tools/gw.sh.
val outside = File(System.getProperty("user.home"), ".keyz-legacy-projects").apply { mkdirs() }
rootProject.name = "KeYZClientLegacy"
rootProject.projectDir = outside
include(":keyz")
project(":keyz").projectDir = settingsDir

stonecutter {
    create(":keyz") {
        versions("1.8.9", "1.12.2")
        // The version the code in src/ is written for
        vcsVersion = "1.12.2"
    }
}

gradle.settingsEvaluated {
    for (version in project(":keyz").children) {
        version.projectDir = File(outside, "versions/" + version.name).apply { mkdirs() }
        // the shared build script, relative to the moved project folder
        version.buildFileName = version.projectDir.toPath().relativize(settingsDir.toPath().resolve("build.gradle.kts"))
            .toString().replace(File.separatorChar, '/')
    }
}
