# Starsector mods by PointlessEngineering

This repository holds small mods for [Starsector](https://fractalsoftworks.com/).

## The mods

| Mod | What it does |
| --- | --- |
| [Default Character and Faction Names](DefaultCharacterNames/) | Pre-fills the new-game screen, and optionally the faction setup dialog, with default names. Supports LunaLib config. |
| [Remnant Blueprint Package](RemnantBlueprintPackage/) | Adds a very rare findable Remnant blueprint package for non-restricted Remnant content. Also adds it to the Nex care package. |
| [Modded Masteries](ModdedMasteries/) | Shared core for the Modded Masteries packs, which give other mods' ships curated [Ship Mastery System](https://github.com/qcwxezda/Starsector-Ship-Mastery-System) trees. Each pack needs it. |
| [Modded Masteries: Secrets of the Frontier](MM-SotF/) | Mastery trees for Secrets of the Frontier's Dustkeeper drones and droneships, and for Sierra's Pledge and Vow. |
| [Modded Masteries: DEX](MM-DEX/) | Mastery trees for Domain Explorarium Expansion's automated derelicts, and for DEX Derelict Accessories' Dustkeeper proxies and pirate Hacked Drones. |

Each mod's folder has its own README.

## Installing

1. Open the [Releases page](https://github.com/pointless-engineering/starsector-mods/releases)
   and download the zip for the mod you want.
2. Unzip it into Starsector's `mods/` folder. Each zip holds one folder, such
   as `DefaultCharacterNames/`, which must end up directly inside `mods/`.
   `ModdedMasteries-All.zip` holds the Modded Masteries core and all of its
   packs, one folder each; all of the folders go into `mods/`.
3. Start Starsector and enable the mod in the launcher's mod list.

You can also use TriOS to install these. Each mod supports Version Checker,
so it can tell you when an update is out.

Check the mod's README for other mods it needs or can use.

## Building from source

### Prerequisites

* JDK 17 or later
* a Starsector install with the following mods already installed:
  * LunaLib
  * Ship Mastery System

Tell the build pipeline where the game is, in one of two ways:

* create a file `local.properties` at the repository root containing
  `starsector.dir=/path/to/Starsector`; or
* set the environment variable `STARSECTOR_DIR` to the game folder.

`local.properties` is used if both are set. On Windows, point it at the
folder that contains `starsector-core`, and write the path with forward
slashes in `local.properties`.

### Build

| Command | What it does |
| --- | --- |
| `./gradlew validate` | Checks each mod's JSON, CSV and `mod_info.json`. |
| `./gradlew build` | Compiles each mod and writes its jar to `<Mod>/jars/`. |
| `./gradlew packageMod` | Builds a release zip per mod in `build/dist/`. |
| `./gradlew packageModdedMasteries` | Builds `build/dist/ModdedMasteries-All.zip`: the Modded Masteries core and every pack, one folder each. |

(Note: The Windows build is not tested.)

## License

[CC0 1.0](LICENSE), unless and where stated otherwise.

## Contributing

Bug reports and pull requests are welcome. See [CONTRIBUTING.md](CONTRIBUTING.md)
for what a bug report needs.

## Misc

<details>

<summary>AI usage disclaimer</summary>

Some or all of the assets in these mods were generated with AI tools:

* Code and data: Claude Opus 5.5 and 5.6

</details>
