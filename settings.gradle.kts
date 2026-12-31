// Each project included here is a Starsector mod folder. The "starsector-mod"
// convention plugin from the included build in build-logic/ configures them.
pluginManagement {
    includeBuild("build-logic")
}

rootProject.name = "starsector-mods"

include("DefaultCharacterNames")
include("RemnantBlueprintPackage")
include("ModdedMasteries")
include("MM-SotF")
include("MM-DEX")
