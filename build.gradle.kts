import java.security.MessageDigest
import java.util.HexFormat
import java.time.Duration

plugins {
    kotlin("jvm") version "1.9.25"
    id("net.minecraftforge.gradle") version "6.0.54"
}
apply(from = "gradle/compare.gradle.kts")
kotlin { jvmToolchain(17) }
version = "0.1.0"
val localMods = layout.buildDirectory.dir("local-maven").get().asFile
repositories {
    mavenCentral()
    maven("https://maven.minecraftforge.net")
    maven("https://thedarkcolour.github.io/KotlinForForge/")
    maven("https://maven.createmod.net")
    maven("https://maven.ithundxr.dev/mirror")
    maven(localMods) {
        content { includeGroup("preview.local") }
        metadataSources { artifact() }
    }
}
fun mapped(id: String): Any = extensions.getByName("fg").withGroovyBuilder { "deobf"(id) }!!
dependencies {
    minecraft("net.minecraftforge:forge:1.20.1-47.4.13")
    implementation("thedarkcolour:kotlinforforge:4.11.0")
    implementation(mapped("net.createmod.ponder:Ponder-Forge-1.20.1:1.0.91"))
    runtimeOnly(mapped("dev.engine-room.flywheel:flywheel-forge-1.20.1:1.0.5"))
    providers.gradleProperty("previewMods").orNull?.let { dir ->
        val jars = file(dir).listFiles()?.filter { it.extension == "jar" }.orEmpty()
        require(jars.isNotEmpty()) { "previewMods must contain trusted reobfuscated mod jars" }
        jars.forEach { jar ->
            val hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(jar.readBytes()))
            val target = localMods.resolve("preview/local/mod-$hash/1/mod-$hash-1.jar")
            if (!target.exists()) { target.parentFile.mkdirs(); jar.copyTo(target) }
            runtimeOnly(mapped("preview.local:mod-$hash:1"))
        }
    }
    testImplementation("org.junit.jupiter:junit-jupiter:5.10.2")
}
tasks.test { useJUnitPlatform() }
val captureDir = file(providers.gradleProperty("out").getOrElse("build/captures/${System.currentTimeMillis()}"))
minecraft {
    mappings("official", "1.20.1")
    runs.create("client") {
        workingDirectory(file("build/client"))
        mods.create("ponder_harness") { source(sourceSets.main.get()) }
        property("ponderHarness.item", providers.gradleProperty("item").getOrElse("minecraft:bricks"))
        property("ponderHarness.scene", providers.gradleProperty("scene").getOrElse("ponder_harness:anchor"))
        property("ponderHarness.ticks", providers.gradleProperty("ticks").getOrElse("20,60"))
        property("ponderHarness.out", captureDir.absolutePath)
        property("mixin.env.remapRefMap", "true")
        property("mixin.env.refMapRemappingFile", file("build/createSrgToMcp/output.srg").absolutePath)
        property("forge.logging.console.level", "warn")
        args("--width", "960", "--height", "540")
    }
}
tasks.matching { it.name == "runClient" }.configureEach {
    timeout.set(Duration.ofMinutes(6))
    doFirst {
        require(!captureDir.exists()) { "Output already exists: $captureDir" }
        val options = file("build/client/options.txt")
        if (!options.exists()) {
            options.parentFile.mkdirs()
            options.writeText("onboardAccessibility:false\nrenderDistance:3\nsimulationDistance:5\nenableVsync:false\nmaxFps:30\n".trimIndent())
        }
    }
    doLast { check(captureDir.resolve("result.json").isFile) { "Client exited without a complete capture in $captureDir" } }
}
