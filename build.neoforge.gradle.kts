plugins {
    id("java-library")
    id("net.neoforged.moddev") version "2.0.148"
    id("net.darkhax.curseforgegradle") version "1.3.33"
    id("com.modrinth.minotaur") version "2.10.0"
}

val mcVersion = sc.current.version
val loader = "neoforge"
val modId = property("mod_id").toString()
val legacy1211 = mcVersion.startsWith("1.21")
val javaVersion = if (legacy1211) 21 else 25
val mixinConfigName = if (legacy1211) "armorcurve-legacy.mixins.json" else "armorcurve.mixins.json"
val unusedMixinConfig = if (legacy1211) "armorcurve.mixins.json" else "armorcurve-legacy.mixins.json"

// The shared src/ tree carries everything that is identical across versions. Small
// version-specific shims live in src/compat/<set>/java and are selected per node.
val platformSet = when {
    legacy1211 -> "mc1211"
    mcVersion == "26.1.2" || mcVersion == "26.2" -> "mc262"
    else -> "mc26x"
}
val uiSet = when {
    legacy1211 -> "ui1211"
    mcVersion == "26.1.2" -> "ui2612"
    mcVersion == "26.4" -> "ui264"
    else -> "ui26x"
}

version = property("mod_version").toString()
group = property("mod_group_id").toString()

base {
    archivesName.set("$modId-$mcVersion-$loader")
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(javaVersion))
}

sourceSets.main.get().java.srcDir(rootProject.file("src/compat/$platformSet/java"))
sourceSets.main.get().java.srcDir(rootProject.file("src/compat/$uiSet/java"))

neoForge {
    version = property("neo_version").toString()

    runs {
        register("client") {
            client()
            systemProperty("neoforge.enabledGameTestNamespaces", modId)
        }
        register("server") {
            server()
            programArgument("--nogui")
            systemProperty("neoforge.enabledGameTestNamespaces", modId)
        }
    }

    mods {
        register(modId) {
            sourceSet(sourceSets.main.get())
        }
    }
}

// The test source set needs the NeoForge/Minecraft compile classpath that ModDevGradle adds
// to `main`; without it the shared JUnit tests cannot see the game classes.
sourceSets.named("test") {
    val main = sourceSets.main.get()
    compileClasspath = compileClasspath + main.compileClasspath
    runtimeClasspath = runtimeClasspath + main.runtimeClasspath
}

dependencies {
    testImplementation("org.junit.jupiter:junit-jupiter:5.11.3")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

// Expands ${...} placeholders in src/main/templates into a real META-INF/neoforge.mods.toml.
// Capture the project properties before the task block: inside ProcessResources, `property`
// resolves to the task's own input-property API.
val metaMinecraftVersion = property("minecraft_version").toString()
val metaMinecraftRange = property("minecraft_version_range").toString()
val metaNeoVersion = property("neo_version").toString()
val metaModName = property("mod_name").toString()
val metaModLicense = property("mod_license").toString()
val metaModVersion = property("mod_version").toString()
val metaModAuthors = property("mod_authors").toString()

val generateModMetadata = tasks.register<ProcessResources>("generateModMetadata") {
    val replaceProperties = mapOf(
        "minecraft_version" to metaMinecraftVersion,
        "minecraft_version_range" to metaMinecraftRange,
        "neo_version" to metaNeoVersion,
        "mod_id" to modId,
        "mod_name" to metaModName,
        "mod_license" to metaModLicense,
        "mod_version" to metaModVersion,
        "mod_authors" to metaModAuthors,
        "mixin_config" to mixinConfigName,
        // 1.21.1 (FML 4) still requires the loader declaration; 26.x dropped it.
        "mod_loader_header" to if (legacy1211) "modLoader=\"javafml\"\nloaderVersion=\"[4,)\"\n" else ""
    )
    inputs.properties(replaceProperties)
    expand(replaceProperties)
    from(rootProject.file("src/main/templates"))
    into(layout.buildDirectory.dir("generated/sources/modMetadata"))
}
sourceSets.main.get().resources.srcDir(generateModMetadata)
neoForge.ideSyncTask(generateModMetadata)

// Only the mixin config matching this node's Java level ships in the jar.
tasks.processResources {
    exclude(unusedMixinConfig)
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}

tasks.named<Test>("test") {
    useJUnitPlatform()
}

tasks.withType<AbstractArchiveTask>().configureEach {
    isPreserveFileTimestamps = false
    isReproducibleFileOrder = true
}

stonecutter {
    constants["neoforge"] = true
    constants["legacy1211"] = legacy1211
}

/**
 * Dedicated-server safety audit: nothing a server loads may reference client-only code.
 *
 * <p>Any path with a {@code client} package segment is client-only and may only be reached from
 * the guarded branch of the mod constructor. The mod class is the single file allowed to name
 * those classes.</p>
 */
tasks.register("auditServerSafety") {
    group = "verification"
    description = "Fails when server-loaded code can reach a client-only class."
    val javaRoots = listOf(
        rootProject.file("src/main/java"),
        rootProject.file("src/compat/$platformSet/java")
    )
    val mixinConfig = rootProject.file("src/main/resources/$mixinConfigName")
    val reportFile = layout.buildDirectory.file("reports/server-safety.txt")
    inputs.files(javaRoots)
    inputs.file(mixinConfig)
    outputs.file(reportFile)

    doLast {
        val markers = listOf(
            "net.minecraft.client.",
            "com.mojang.blaze3d.",
            "com.mirrorrpg.armorcurve.client."
        )
        val guardedClientBlock = Regex(
            "(?s)if\\s*\\(\\s*PlatformCompat\\.isClient\\(\\)\\s*\\)\\s*\\{.*?\\n        \\}"
        )
        val clientImport = Regex(
            "(?m)^import\\s+com\\.mirrorrpg\\.armorcurve\\.client\\.[\\w.]+;[ \\t]*\\r?\\n"
        )
        val violations = mutableListOf<String>()
        var scanned = 0

        for (root in javaRoots) {
            if (!root.exists()) continue
            for (file in root.walkTopDown()) {
                if (!file.isFile || !file.name.endsWith(".java")) continue
                val relative = root.toPath().relativize(file.toPath()).toString().replace('\\', '/')
                if (relative.contains("/client/")) continue
                scanned++
                var text = file.readText(Charsets.UTF_8)
                if (relative.endsWith("ArmorCurve.java")) {
                    text = text.replace(clientImport, "")
                    text = text.replace(guardedClientBlock, "")
                }
                text.lines().forEachIndexed { index, line ->
                    val trimmed = line.trim()
                    if (trimmed.startsWith("*") || trimmed.startsWith("/*") || trimmed.startsWith("//")) {
                        return@forEachIndexed
                    }
                    for (marker in markers) {
                        if (line.contains(marker)) {
                            violations.add("${relative}:${index + 1}: $trimmed")
                        }
                    }
                }
            }
        }

        val mixinText = mixinConfig.readText(Charsets.UTF_8)
        if (Regex("\"client\"\\s*:").containsMatchIn(mixinText)) {
            violations.add("${mixinConfig.name}: 'client' targets server-side classes")
        }

        val report = reportFile.get().asFile
        report.parentFile.mkdirs()
        if (violations.isNotEmpty()) {
            report.writeText("FAILED\n" + violations.joinToString("\n") + "\n")
            throw GradleException("Dedicated-server safety audit failed:\n" + violations.joinToString("\n"))
        }
        report.writeText(
            "OK: $scanned server-loaded source files and the mixin config reference no client-only class.\n"
        )
        logger.lifecycle(report.readText().trim())
    }
}

tasks.named("check") {
    dependsOn("auditServerSafety")
}

// ---------------------------------------------------------------------------
// Store publishing.
//   ./gradlew publishAll                     uploads every node
//   ./gradlew publishAll -Ppublish.dryRun=true   prints the payload, uploads nothing
// Project ids live in gradle.properties; tokens come from the environment or user gradle.properties.
// ---------------------------------------------------------------------------
val modVersion = version.toString()
val loaderLabel = "NeoForge"
val publishDryRun = providers.gradleProperty("publish.dryRun").isPresent
val cfProject = providers.gradleProperty("curseforge_project").orNull.orEmpty()
val mrProject = providers.gradleProperty("modrinth_project").orNull.orEmpty()
val cfToken = providers.environmentVariable("CURSEFORGE_TOKEN").orNull
    ?: providers.gradleProperty("curseforge_token").orNull
val mrToken = providers.environmentVariable("MODRINTH_TOKEN").orNull
    ?: providers.gradleProperty("modrinth_token").orNull
val releaseType = if (mcVersion == "26.4") "beta" else "release"
val publishChangelog = rootProject.file("changelog/$modVersion.md")
    .takeIf { it.isFile }?.readText()?.trim()
    ?: "Initial release for Minecraft $mcVersion on $loader."

if (cfProject.isBlank()) {
    tasks.register("publishCurseForge") {
        group = "publishing"
        doFirst { throw GradleException("curseforge_project is empty in gradle.properties") }
    }
} else {
    tasks.register<net.darkhax.curseforgegradle.TaskPublishCurseForge>("publishCurseForge") {
        group = "publishing"
        description = "Uploads $mcVersion/$loader to CurseForge."
        apiToken = cfToken ?: ""
        debugMode = publishDryRun
        disableVersionDetection()

        val mainFile = upload(cfProject, tasks.named("jar"))
        mainFile.changelog = publishChangelog
        mainFile.changelogType = "markdown"
        mainFile.releaseType = releaseType
        mainFile.displayName = "$modVersion — $loaderLabel $mcVersion"
        mainFile.addGameVersion(mcVersion)
        mainFile.addModLoader(loaderLabel)
        mainFile.addEnvironment("Client")
        mainFile.addEnvironment("Server")
        mainFile.addJavaVersion("Java $javaVersion")

        doFirst {
            if (cfToken.isNullOrBlank() && !publishDryRun) {
                throw GradleException("CURSEFORGE_TOKEN is not set")
            }
        }
    }
}

modrinth {
    token.set(mrToken ?: "")
    projectId.set(mrProject)
    versionNumber.set("$modVersion+$mcVersion-$loader")
    versionName.set("$modVersion — $loaderLabel $mcVersion")
    versionType.set(releaseType)
    // Server-side curve with an optional client editor screen.
    environment.set("server_only_client_optional")
    uploadFile.set(tasks.named("jar"))
    gameVersions.add(mcVersion)
    loaders.add(loader)
    changelog.set(publishChangelog)
    debugMode.set(publishDryRun)
}

tasks.matching { it.name == "modrinth" }.configureEach {
    doFirst {
        if (mrProject.isBlank()) throw GradleException("modrinth_project is empty in gradle.properties")
        if (mrToken.isNullOrBlank() && !publishDryRun) throw GradleException("MODRINTH_TOKEN is not set")
    }
}
