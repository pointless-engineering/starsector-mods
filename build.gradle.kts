// The mods themselves are configured by the "starsector-mod" plugin in
// build-logic/. This file only adds the combined Modded Masteries download.

// The core and every pack (projects named MM-<pack>), so a new pack is included
// as soon as settings.gradle.kts lists it.
val moddedMasteries = subprojects.filter { it.name == "ModdedMasteries" || it.name.startsWith("MM-") }
moddedMasteries.forEach { evaluationDependsOn(it.path) }

tasks.register<Zip>("packageModdedMasteries") {
    group = "build"
    description = "Builds build/dist/ModdedMasteries-All.zip: the Modded Masteries core and all packs, one folder each."
    destinationDirectory = layout.buildDirectory.dir("dist")
    // No version in the name, so that a "latest release" link to it stays the same.
    archiveFileName = "ModdedMasteries-All.zip"
    isPreserveFileTimestamps = false
    isReproducibleFileOrder = true
    duplicatesStrategy = DuplicatesStrategy.FAIL
    // Unpacked from the mods' own release zips, so that both downloads hold the same files.
    moddedMasteries.forEach { mod ->
        val zip = mod.tasks.named<Zip>("packageMod")
        dependsOn(zip)
        from(zipTree(zip.flatMap { it.archiveFile }))
    }
}
