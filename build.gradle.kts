import java.net.URI
import java.security.MessageDigest

plugins { java }

group = "com.mira"
version = "0.1.8"

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://maven.enginehub.org/repo/")
}

val miraCoreVersion = "0.6.1-1.18.2"
val miraCoreSha256 = "33cc05b6e3157a14d3ce30398d370bd41bb7b5967c60f8c284343d9a77c398b6"
val miraCoreJar = layout.projectDirectory.file("libs/MiraCore_1.18.2.jar").asFile
val miraFactionsVersion = "0.2.33-1.18.2"
val miraFactionsSha256 = "1c59de883bd050717b5481a30237d14b426df27ab090a30e35557bcb0760f3c2"
val miraFactionsJar = layout.projectDirectory.file("libs/MiraFactions_1.18.2.jar").asFile

fun sha256(file: File): String {
    val digest = MessageDigest.getInstance("SHA-256")
    return digest.digest(file.readBytes()).joinToString("") { "%02x".format(it) }
}

fun downloadVerified(url: String, target: File, expectedSha256: String) {
    if (target.exists() && sha256(target) == expectedSha256) return
    target.parentFile.mkdirs()
    URI(url).toURL().openStream().use { input ->
        target.outputStream().use { output -> input.copyTo(output) }
    }
    check(sha256(target) == expectedSha256) {
        "Downloaded dependency failed SHA-256 verification: ${target.name}"
    }
}

val downloadMiraDependencies by tasks.registering {
    doLast {
        downloadVerified(
            "https://github.com/FiveSOCE/Mira-core/releases/download/dev-1.18.2/MiraCore_1.18.2.jar",
            miraCoreJar, miraCoreSha256
        )
        downloadVerified(
            "https://github.com/FiveSOCE/Mira-Factions/releases/download/dev-1.18.2/MiraFactions_1.18.2.jar",
            miraFactionsJar, miraFactionsSha256
        )
    }
}

val paperApiVersion = providers.gradleProperty("paperApiVersion").orElse("1.18.2-R0.1-SNAPSHOT")
val compileJavaVersion = providers.gradleProperty("compileJavaVersion").map(String::toInt).orElse(17)
val bytecodeJavaVersion = providers.gradleProperty("bytecodeJavaVersion").map(String::toInt).orElse(17)

dependencies {
    compileOnly("io.papermc.paper:paper-api:${paperApiVersion.get()}")
    compileOnly("com.sk89q.worldedit:worldedit-bukkit:7.2.12") {
        exclude(group = "com.google.guava", module = "guava")
        exclude(group = "com.google.code.gson", module = "gson")
    }
    compileOnly(files(miraCoreJar))
    compileOnly(files(miraFactionsJar))

    testImplementation(platform("org.junit:junit-bom:5.11.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
}

java { toolchain.languageVersion.set(JavaLanguageVersion.of(compileJavaVersion.get())) }

tasks.withType<JavaCompile>().configureEach {
    dependsOn(downloadMiraDependencies)
    options.encoding = "UTF-8"
    options.release.set(bytecodeJavaVersion.get())
}

tasks.test { useJUnitPlatform() }

tasks.processResources {
    filesMatching("plugin.yml") {
        expand("version" to project.version)
    }
}

tasks.jar { archiveFileName.set("MiraAirdrops_1.18.2.jar") }
