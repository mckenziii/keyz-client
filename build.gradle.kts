plugins {
    // Applies the right Fabric Loom for this version (see settings.gradle.kts)
    id("dev.kikugie.loom-back-compat")
}

// Built once per Minecraft version listed in settings.gradle.kts; sc.current is the one being built.
val mc = sc.current.version
version = "${sc.properties["mod.version"]}+$mc"
base.archivesName = sc.properties["mod.archives"]

val requiredJava: JavaVersion = when {
    sc.current.parsed >= "26.1" -> JavaVersion.VERSION_25
    sc.current.parsed >= "1.20.5" -> JavaVersion.VERSION_21
    else -> JavaVersion.VERSION_17
}

// BseFndr is bundled (Base Finding + Donut panels) where a BseFndr build for this version exists
val bsefndr = true // a BseFndr build exists for every version KeYZ supports (1.0.1+<mc> in libs/maven)

repositories {
    maven {
        name = "bsefndr-local"
        url = uri(rootProject.file("libs/maven"))
        content { includeGroup("dev.bsefndr") }
    }
    mavenCentral()
}

dependencies {
    minecraft("com.mojang:minecraft:$mc")
    loomx.applyMojangMappings()
    modImplementation("net.fabricmc:fabric-loader:${sc.properties["deps.fabric_loader"]}")
    modImplementation("net.fabricmc.fabric-api:fabric-api:${sc.properties["deps.fabric_api"]}")

    compileOnly("org.projectlombok:lombok:1.18.42")
    annotationProcessor("org.projectlombok:lombok:1.18.42")

    include(implementation("io.github.llamalad7:mixinextras-fabric:0.4.1")!!)

    if (bsefndr) {
        modImplementation("dev.bsefndr:bsefndr:1.0.1+$mc")
        include("dev.bsefndr:bsefndr:1.0.1+$mc")
    }

    // For prodClient: launch the built jar the way a launcher does
    productionRuntimeMods("net.fabricmc.fabric-api:fabric-api:${sc.properties["deps.fabric_api"]}")
}

loom {
    // The access widener can hold //? version conditions too
    val processed = sc.process(rootProject.file("src/main/resources/minced.accesswidener"), "build/processed.accesswidener")
    // 26.x isn't obfuscated: Loom reads the widener in the official (= Mojang) namespace there
    accessWidenerPath = if (sc.current.parsed >= "26.1") {
        val official = layout.buildDirectory.file("official.accesswidener").get().asFile
        official.parentFile.mkdirs()
        official.writeText(processed.readText().replaceFirst(Regex("""^accessWidener\s+v2\s+named"""), "accessWidener\tv2\tofficial"))
        official
    } else processed
}

java {
    withSourcesJar()
    targetCompatibility = requiredJava
    sourceCompatibility = requiredJava
    toolchain {
        // JDK 23 builds Java 17/21 jars; 26.x needs Java 25 (JDK 25 or newer)
        languageVersion = JavaLanguageVersion.of(if (requiredJava >= JavaVersion.VERSION_25) 25 else 23)
    }
}

tasks {
    withType<JavaCompile>().configureEach {
        options.release = requiredJava.majorVersion.toInt()
        options.encoding = "UTF-8"
    }

    processResources {
        val props = mapOf(
            "version" to project.version.toString(),
            "minecraft" to sc.properties["mod.mc_compat"],
            "java" to requiredJava.majorVersion,
        )
        props.forEach { (k, v) -> inputs.property(k, v) }
        filesMatching("fabric.mod.json") { expand(props) }
        filesMatching("*.mixins.json") { expand("java" to "JAVA_${requiredJava.majorVersion}") }
        // 26.x jars aren't remapped, so the packed widener must already be in the runtime (official) namespace
        val officialWidener = sc.current.parsed >= "26.1"
        inputs.property("officialWidener", officialWidener)
        if (officialWidener) {
            filesMatching("minced.accesswidener") {
                filter { line -> line.replace(Regex("""^accessWidener\s+v2\s+named"""), "accessWidener\tv2\tofficial") }
            }
        }
    }

    // Release jar: KeYZClient<version>+<minecraft>.jar
    loomx.modJar.configure {
        archiveFileName = "${sc.properties["mod.archives"]}${sc.properties["mod.version"]}+$mc.jar"
    }

    jar {
        from(rootProject.file("LICENSE")) { rename { "${it}_KeYZClient" } }
    }

    // Launch the built jar like a launcher does, offline, in build/run-prod.
    // -Pselftest / -PselftestQuick / -PselftestCrystal run free.minced.selftest.SelfTest (writes selftest-report.txt);
    // -PglobalChatUrl=ws://127.0.0.1:8787/ws tests global chat against a local relay (wrangler dev).
    register<net.fabricmc.loom.task.prod.ClientProductionRunTask>("prodClient") {
        runDir = layout.buildDirectory.dir("run-prod")
        if (project.hasProperty("selftest") || project.hasProperty("selftestQuick") || project.hasProperty("selftestCrystal")) {
            jvmArgs.add("-Dkeyz.selftest=true")
        }
        if (project.hasProperty("selftestCrystal")) jvmArgs.add("-Dkeyz.selftest.crystal=true")
        if (project.hasProperty("selftestQuick")) jvmArgs.add("-Dkeyz.selftest.quick=true")
        if (project.hasProperty("globalChatUrl")) jvmArgs.add("-Dkeyz.globalchat.url=" + project.property("globalChatUrl"))
    }
}
