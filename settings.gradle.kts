pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
        maven("https://maven.fabricmc.net/") { name = "Fabric" }
        maven("https://maven.kikugie.dev/releases") { name = "KikuGie Releases" }
        maven("https://maven.kikugie.dev/snapshots") { name = "KikuGie Snapshots" }
    }
}

plugins {
    // One codebase for every Minecraft version: https://stonecutter.kikugie.dev
    id("dev.kikugie.stonecutter") version "0.10"
    // Picks the right Fabric Loom for each version (remapping up to 1.21.11, none for 26.x)
    id("dev.kikugie.loom-back-compat") version "0.4.3"
    // Downloads a JDK toolchain when the right one isn't installed
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

stonecutter {
    create(rootProject) {
        // Each is one jar; stonecutter.properties.toml says which Minecraft versions it covers.
        versions("1.20.1", "1.20.2", "1.20.4", "1.20.6", "1.21.1", "1.21.3", "1.21.4", "1.21.5", "1.21.8", "1.21.10", "1.21.11", "26.1", "26.2", "26.3")
        // The version the code in git is written for
        vcsVersion = "1.21.11"
    }
}

rootProject.name = "KeYZClient"
