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
    // BseFndr builds for each Minecraft version, shared with the modern build (../libs/maven in the repository)
    maven {
        name = "bsefndr-local"
        url = uri(parent!!.file("../libs/maven"))
        content { includeGroup("dev.bsefndr") }
    }
    mavenCentral()
}

dependencies {
    minecraft("com.mojang:minecraft:$mc")
    mappings(legacy.yarn(mc, property("deps.yarn_build").toString()))
    modImplementation("net.fabricmc:fabric-loader:${property("deps.fabric_loader")}")

    // Modern Minecraft's maths library, which KeYZ's rendering uses; bundled inside the jar
    implementation("org.joml:joml:1.10.8")
    include("org.joml:joml:1.10.8")

    // BseFndr (Base Finding + Donut panels, see free.minced.bsefndr), bundled inside the jar like on 1.20.1-26.3
    modImplementation("dev.bsefndr:bsefndr:1.0.1+$mc")
    include("dev.bsefndr:bsefndr:1.0.1+$mc")

    // Modern Java syntax (switch expressions, var, instanceof patterns) compiled for Java 8
    annotationProcessor("com.pkware.jabel:jabel-javac-plugin:1.0.1-1")
    // its @Desugar marks records, which it turns into plain Java 8 classes
    compileOnly("com.pkware.jabel:jabel-javac-plugin:1.0.1-1")
    annotationProcessor("net.bytebuddy:byte-buddy:1.17.5")
    annotationProcessor("net.bytebuddy:byte-buddy-agent:1.17.5")
}

loom {
    // BseFndr injects the same modern method names (getX(), ...) under its own interfaces; compile against KeYZ's only
    interfaceInjection {
        enableDependencyInterfaceInjection = false
    }
    runs {
        named("client") {
            // -Pselftest: KeYZ's self test (makes a world, checks every module, writes run/selftest-report.txt, quits)
            if (project.hasProperty("selftest")) {
                vmArg("-Dkeyz.selftest=true")
                // a 1600x900 window, for the click GUI / HUD screenshots
                programArgs("--width", "1600", "--height", "900")
            }
            // -PglobalChatUrl=ws://127.0.0.1:8787/ws tests global chat against a local relay; self-test games never use
            // the real relay (BseFndr's chat gets the same test URL, though it must stay off next to KeYZ's)
            if (project.hasProperty("globalChatUrl")) {
                vmArg("-Dkeyz.globalchat.url=" + project.property("globalChatUrl"))
                vmArg("-Dbsefndr.globalchat.url=" + project.property("globalChatUrl"))
            } else if (project.hasProperty("selftest")) {
                // no relay to test against: even if BseFndr's chat started, it couldn't reach the real one
                vmArg("-Dbsefndr.globalchat.url=ws://127.0.0.1:9/no-test-relay")
            }
        }
    }
    // Dev runs play in the build directory (outside the source tree, which is synced by OneDrive)
    runConfigs.configureEach {
        runDir = projectDir.toPath().relativize(layout.buildDirectory.dir("run").get().asFile.toPath()).toString()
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

    // Self-test games are muted, never pause when unfocused and use GUI scale 2. Written right before launch.
    named("runClient") {
        if (project.hasProperty("selftest")) {
            doFirst {
                val runDir = layout.buildDirectory.dir("run").get().asFile
                val file = runDir.resolve("options.txt")
                file.parentFile.mkdirs()
                val wanted = linkedMapOf("soundCategory_master" to "0.0", "pauseOnLostFocus" to "false", "guiScale" to "2",
                    "tutorialStep" to "none")
                val lines = if (file.exists()) file.readLines().toMutableList() else mutableListOf()
                wanted.forEach { (key, value) ->
                    val i = lines.indexOfFirst { it.startsWith("$key:") }
                    if (i >= 0) lines[i] = "$key:$value" else lines.add("$key:$value")
                }
                file.writeText(lines.joinToString("\n", postfix = "\n"))
            }
        }
    }
}
