plugins {
    id("net.fabricmc.fabric-loom-remap") version "1.16-SNAPSHOT"
    id("legacy-looming") version "1.16-SNAPSHOT"
}

// KeYZ Client for Minecraft 1.8.9 and 1.12.2 on Legacy Fabric (Java 8). Built once per version in settings.gradle.kts.
val mc = sc.current.version
val modVersion = property("mod.version").toString()
version = "$modVersion+$mc"
base.archivesName = "KeYZClient"

repositories {
    mavenCentral()
}

dependencies {
    minecraft("com.mojang:minecraft:$mc")
    mappings(legacy.yarn(mc, property("deps.yarn_build").toString()))
    modImplementation("net.fabricmc:fabric-loader:${property("deps.fabric_loader")}")

    // Modern Minecraft's maths library, which KeYZ's rendering uses; bundled inside the jar
    implementation("org.joml:joml:1.10.8")
    include("org.joml:joml:1.10.8")

    // Modern Java syntax (switch expressions, var, instanceof patterns) compiled for Java 8
    annotationProcessor("com.pkware.jabel:jabel-javac-plugin:1.0.1-1")
    // its @Desugar marks records, which it turns into plain Java 8 classes
    compileOnly("com.pkware.jabel:jabel-javac-plugin:1.0.1-1")
    annotationProcessor("net.bytebuddy:byte-buddy:1.17.5")
    annotationProcessor("net.bytebuddy:byte-buddy-agent:1.17.5")
}

loom {
    runs {
        named("client") {
            // -Pselftest: KeYZ's self test (makes a world, checks every module, writes run/selftest-report.txt, quits)
            if (project.hasProperty("selftest")) vmArg("-Dkeyz.selftest=true")
            runDir = "run"
        }
    }
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(23)
    }
}

tasks {
    withType<JavaCompile>().configureEach {
        sourceCompatibility = "17"
        options.release = 8
        options.encoding = "UTF-8"
        options.compilerArgs.addAll(listOf("-Xmaxerrs", "2500"))
        options.isFork = true
        options.forkOptions.memoryMaximumSize = "2g"
    }

    processResources {
        val props = mapOf("version" to project.version.toString(), "minecraft" to mc)
        props.forEach { (k, v) -> inputs.property(k, v) }
        filesMatching("fabric.mod.json") { expand(props) }
    }

    remapJar {
        archiveFileName = "KeYZClient$modVersion+$mc.jar"
    }
}
