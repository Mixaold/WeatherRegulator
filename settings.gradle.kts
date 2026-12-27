pluginManagement {
    repositories {
        val localPlugins = file("E:/Prochee/Coding/MINECRAFT - TestRig/cache/local-plugins")
        if (localPlugins.isDirectory) {
            maven(localPlugins.toURI()) { name = "Local Cached Plugins" }
        }
        gradlePluginPortal()
        mavenCentral()
        maven("https://maven.fabricmc.net/") { name = "Fabric" }
        maven("https://maven.minecraftforge.net/") { name = "MinecraftForge" }
        maven("https://maven.creeperhost.net/") { name = "NeoForge Mirror" }
        maven("https://maven.kikugie.dev/releases") {
            name = "KikuGie Releases"
            content { includeGroupByRegex("dev\\.kikugie.*") }
        }
    }
}

plugins {
    id("dev.kikugie.stonecutter") version "0.9.8"
    id("dev.kikugie.loom-back-compat") version "0.4.2"
    id("net.minecraftforge.gradle") version "7.0.42" apply false
    id("net.neoforged.moddev") version "2.0.147" apply false
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

stonecutter {
    create(rootProject) {
        // Fabric (also compatible with Quilt Loader)
        versions(
            "1.21.1-fabric" to "1.21.1",
            "1.21.5-fabric" to "1.21.5",
            "1.21.10-fabric" to "1.21.10",
            "26.1.2-fabric" to "26.1.2",
            "26.3-fabric" to "26.3",
            "26.4-fabric" to "26.4"
        ).buildscript("build.fabric.gradle.kts")

        // Forge (1.21.1-26.4 Mojang-runtime)
        versions(
            "1.21.1-forge" to "1.21.1",
            "1.21.5-forge" to "1.21.5",
            "1.21.10-forge" to "1.21.10",
            "26.1.2-forge" to "26.1.2",
            "26.3-forge" to "26.3",
            "26.4-forge" to "26.4"
        ).buildscript("build.forge.gradle.kts")

        // NeoForge
        versions(
            "1.21.1-neoforge" to "1.21.1",
            "1.21.5-neoforge" to "1.21.5",
            "1.21.10-neoforge" to "1.21.10",
            "26.1.2-neoforge" to "26.1.2",
            "26.3-neoforge" to "26.3",
            "26.4-neoforge" to "26.4"
        ).buildscript("build.neoforge.gradle.kts")

        vcsVersion = "26.3-fabric"
    }
}

rootProject.name = "weatherregulator"
