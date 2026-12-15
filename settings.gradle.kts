pluginManagement {
    repositories {
        gradlePluginPortal()
        maven("https://maven.neoforged.net/releases") { name = "NeoForged" }
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
    id("dev.kikugie.stonecutter") version "0.10.1"
}

rootProject.name = "ArmorCurve"

stonecutter {
    create(rootProject) {
        // One shared src/ tree; each node is a (Minecraft, loader) pair. The node's logical
        // version is the Minecraft version, so Stonecutter comparisons stay readable.
        fun match(version: String, vararg loaders: String) =
            loaders.forEach { version("$version-$it", version).buildscript = "build.$it.gradle.kts" }

        match("26.4", "neoforge")
        match("26.3", "neoforge")
        match("26.2", "neoforge")
        match("26.1.2", "neoforge")
        match("1.21.1", "neoforge")

        vcsVersion = "26.3-neoforge"
    }
}
