# Modded Masteries

The shared core of the Modded Masteries packs. Each pack is a separate mod that
gives one other mod's ships curated
[Ship Mastery System](https://github.com/qcwxezda/Starsector-Ship-Mastery-System)
mastery trees.

Install it together with a pack that needs it. On its own it adds no presets
or hull assignments, only the few ship-system masteries below, which packs for
different mods share.

## Requirements

* Starsector 0.98.5a-RC10.
* Ship Mastery System 2.1.1 (and its own requirements). Tested against 2.1.1
  only: the effects subclass SMS's own effect classes, so a later SMS version
  that renames or changes them can break this mod at game start.

## What it contains

* `TaggedHullPresetCheck`: a base class for Ship Mastery System preset checks
  that match hulls by tag, optionally only automated hulls and optionally not
  stations. Packs subclass it to give a faction's ships their own preset.
* Ship-system masteries for **vanilla** system ids that Ship Mastery System
  doesn't cover and that several mods' ships use. They live here, rather than
  in one pack, because packs don't depend on each other.

### Ship-system masteries

Each is SMS's own effect, with its balance and text, keyed to a different
vanilla system. They enter the random pool of every hull with that system,
and NPC fleets use them with SMS's weights, exactly as the originals do.
Effect ids are `pleng_mm_core_<Name>`.

| System | Effects (SMS original) |
|---|---|
| Degraded Phase Skimmer (`displacer_degraded`) | `DegradedFastSkimmer` (FastSkimmer), `DegradedSkimmerDR` (SkimmerDR), `DegradedSkimmerEMP` (SkimmerEMP) |

The Degraded Phase Skimmer is the Phase Skimmer with 2 charges instead of 3
and slower regeneration, so all three Phase Skimmer masteries work on it
unchanged.

Not covered: the Active Flare Launcher (`flarelauncher_active`). SMS's only
flare-launcher system mastery, FlareRegen, makes a charge-based launcher
regenerate charges, and the Active Flare Launcher has no charges (it is
cooldown-only), so the effect would do nothing.

**Ships affected even without a pack.** Because the effects key on a vanilla
system id, they reach every hull with that system, whichever mod it comes
from. In vanilla that is the **Wolf (P)** (`wolf_d_pirates`); its curated
capstone from SMS is unchanged, but its random levels can now roll these
effects. Mods' hulls with this system include Emergent Threats' EX prototypes
and IX Revival's Radiant and Ionos.

## Save compatibility

Safe to add to existing saves. Adding effects to the random pool changes what
SMS rolls for hulls with a Degraded Phase Skimmer, so **their random mastery
levels in an existing save will probably be re-rolled**. Removing the mod also
means removing every pack that depends on it.

## Misc

<details>

<summary>AI usage disclaimer</summary>

Some or all of the assets in this mod were generated with AI tools:

* Code and data: Claude Opus 5.5

</details>
