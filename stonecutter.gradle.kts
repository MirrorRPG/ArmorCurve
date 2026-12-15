plugins {
    id("dev.kikugie.stonecutter")
}

// The version whose source state is committed to VCS. Keep it on the newest stable NeoForge node.
stonecutter active "26.3-neoforge"

// Stonecutter 0.10 dropped the old `chiseled*` aggregates, so keep the familiar names:
// they simply fan out to every node's `test` / `build` task.
val nodePaths = subprojects.map { it.path }

tasks.register("chiseledTest") {
    group = "build"
    description = "Runs the test suite of every Stonecutter node."
    dependsOn(nodePaths.map { "$it:test" })
}

tasks.register("chiseledBuild") {
    group = "build"
    description = "Builds every Stonecutter node."
    dependsOn(nodePaths.map { "$it:build" })
}

// Fan the node publishes out to one command. Add -Ppublish.dryRun=true to preview.
// `test` is a dependency on purpose: never publish a red build.
tasks.register("publishAll") {
    group = "publishing"
    description = "Uploads every node to CurseForge and Modrinth."
    dependsOn(nodePaths.flatMap { listOf("$it:test", "$it:publishCurseForge", "$it:modrinth") })
}

tasks.register("publishModrinth") {
    group = "publishing"
    description = "Uploads every node to Modrinth only."
    dependsOn(nodePaths.map { "$it:modrinth" })
}

tasks.register("publishCurseForgeAll") {
    group = "publishing"
    description = "Uploads every node to CurseForge only."
    dependsOn(nodePaths.map { "$it:publishCurseForge" })
}
