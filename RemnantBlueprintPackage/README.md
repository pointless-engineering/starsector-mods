# Remnant Blueprint Package

Adds a very rare blueprint package for Remnant stuff.

## Requirements

* Starsector 0.98.5a-RC9.
* Optional: [Nexerelin](https://github.com/Histidine91/Nexerelin). With it,
  the package is also offered when you set up your own faction at the start of
  a game (see below). Tested with Nexerelin 0.12.3b.

## What the package teaches

The package's contents are worked out from tags in the game's data while the
game runs, not from a fixed list. So Remnant content from other mods is
included if it is tagged the same way as the game's own.

* **Ships:** Remnant ships that can be recovered. In the base game these are
  the Glimmer, Lumen, Fulgent, Scintilla, Brilliant, Apex, Radiant and Nova.
* **Fighter wings:** Remnant drone wings. In the base game these are the Spark,
  Lux and Flash.
* **Weapons:** Remnant weapons that no dealer sells (tagged `no_dealer`),
  which other mods may add. The base game has none. The Remnant weapons in the
  base game, such as the Gauss Cannon, lack that tag, so they aren't
  included.

Not included:

* anything tagged as restricted, or as never dropping as loot;
* anything that another mod gives out only through a package of its own that
  is restricted or never drops;
* the Remnant Nexus station.

## Where to find it

The package is eligible to drop as loot at a relative weight of 0.05 whenever
the game would drop a blueprint package.

With the [Console Commands](https://github.com/LazyWizard/console-commands)
mod, you can add one to your cargo by typing `addspecial pleng_remnant_bp` in
the console.

## Nexerelin starting package

With Nexerelin, the package is offered in the starting care package. It costs
**200 points**. This is intended as a deliberate cheat option.

## Save compatibility

Safe to add to existing saves. Unsafe to remove.

## Misc

<details>

<summary>AI usage disclaimer</summary>

Some or all of the assets in this mod were generated with AI tools:

* Code and data: Claude Opus 5.5

</details>
