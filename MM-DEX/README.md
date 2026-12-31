# Modded Masteries: DEX

A [Ship Mastery System](https://github.com/qcwxezda/Starsector-Ship-Mastery-System) addon that
gives Domain Explorarium Expansion (DEX) hulls curated capstones (max mastery level).

## Requirements

* Starsector 0.98.5a-RC10.
* Ship Mastery System 2.1.1 (and its own requirements).
* Modded Masteries (the shared core).

Works with Domain Explorarium Expansion and DEX Derelict Accessories, and does nothing without
them: entries for hulls that aren't loaded are ignored. The proxy entries are meant to be used
with **Modded Masteries: Secrets of the Frontier**, whose proxy preset covers every Dustkeeper
proxy drone; this pack's entries then give the DEX proxies their curated B option. Without it,
the listed DEX proxies still get the capstones below, but levels 1–6 come from whatever preset
SMS picks for them.

## What it does

| Hulls | Detection | Capstone |
|---|---|---|
| DEX Derelict Accessories' Dustkeeper proxy drones (27 `DEX_*_proxy` hulls) | per-hull entries | choose **A** `MaxCRFloor` (volume) / **B** curated ship-system mastery (quality) / **C** random tier-4 |
| DEX Derelict Accessories' pirate "Hacked Drone" hulls (14: the `DEX_*_p` hulls, Palahound, Battlement (P)) | per-hull entries | **A** the hull's ship-system mastery / **B** a generic effect for its role / **C** a second fitting system mastery where there is one (table below) |
| DEX automated derelicts tagged `derelict_2` (stations excluded) | preset `pleng_mm_dex_derelict2_drone` via `engineering.pointless.moddedmasteries.dex.Derelict2DroneCheck` | `MaxCRFloor` only, matching SMS's treatment of `derelict` hulls |

- B options are chosen by the hull's primary ship system (e.g. ammo feeder → `AAFRangeDamage`,
  burn drive → `BurnDriveDR`, missile racks → `FMRRegen`). The table is in
  `data/shipmastery/mastery_assignments.json`.
- SMS's random C never duplicates A or B (it skips effects already on that level and unique
  effects anywhere on the hull).
- Vanilla `guardian` (re-tagged `derelict_2` by DEX) keeps SMS's own curated capstone, which
  already offers the floor.
- Levels 1–6 are unchanged (SMS `_DEFAULT_`). SMS's random mode ignores all of this.

## Pirate "Hacked Drone" hulls

DEX Derelict Accessories adds pirate refits of Explorarium drones (tags `pirate_bp`, `pirates`).
They carry none of the derelict or proxy tags and, except Palahound, no built-in `automated`, so
no tag preset matches them: without this pack they get SMS's default random tree, with a random
tier-4 capstone. This pack gives each one a curated max level; levels 1–6 stay SMS's default tree.

* Every one of them uses a vanilla ship system, so option A is SMS's own mastery for it (no new
  code). C is a second mastery for the same system where SMS has one.
* Their drone counterparts (vanilla Warden, Picket, … and DEX's Bailey, Pallisade, …) get only
  `MaxCRFloor` at max level, from SMS's `derelict_drone` preset or this pack's `derelict_2` preset.
  That needs a built-in `automated`, so it carries over only to Palahound, as its B. Where a
  vanilla hull with the same system has an SMS capstone (Kite (P), Manticore (P), Omen, Harbinger,
  Condor, Gryphon, Lasher, Wayfarer), that pair was the starting point.
* Battlement (P)'s hull is a small controller with a Flare Launcher; the fortress drone and its
  shield are modules with Fortress Shield. SMS applies a ship's masteries to its modules, so its
  C, `ReactiveFortressShield`, works on them.
* Not covered: **Stockpile (P)** is a civilian freighter-tanker and keeps SMS's logistic capstone.
  It matches both SMS's cargo and fuel presets with the same score; SMS's preset order currently
  picks cargo (Efficiency Overhaul / Expanded Cargo). The hidden "Outdated" **Battlement (P)**
  (`DEX_battlement_p`) has no entry.

| Hull | Size | System | A | B | C | Why |
|---|---|---|---|---|---|---|
| Warden (P) (`DEX_warden_p`) | F | `ammofeed` | `AAFRangeDamage` | `BallisticFireRateHullLevel` |  | ammo feeder: ballistic damage and range while active, as SMS Lasher; ballistic B as SMS's pirate skins (Kite (P), Manticore (P)); the system has no second mastery |
| Defender (P) (`DEX_defender_p`) | F | `emp` | `EMPEmitterFluxBoost` | `ShieldEfficiencyHardFlux` | `EMPEmitterFragDamage` | EMP emitter on a shielded frigate: SMS Omen's pair; C the frag bolts (SMS Shade (D)'s pick) for its point-defence role |
| Picket (P) (`DEX_picket_p`) | F | `maneuveringjets` | `ManeuveringJetsBoost` | `BallisticFireRateHullLevel` | `ManeuveringJetsDR` | maneuvering jets on a ballistic frigate: SMS Kite (P)'s pair; C jets DR |
| Sentry (P) (`DEX_sentry_p`) | F | `fastmissileracks` | `FMRRegen` | `MissileRoFFluxLevel` | `FMRNoFlux` | fast missile racks on a missile frigate (2 missile, 1 composite): missile ammo regen on use; C racks without flux |
| Pallisade (P) (`DEX_pallisade_p`) | F | `maneuveringjets` | `ManeuveringJetsDR` | `PhasedCRDegradation` | `ManeuveringJetsBoost` | phase frigate with jets and no shield: DR while jets are on; Delicate Machinery shortens its peak time, so slower CR loss while phased; C jets top speed |
| Palahound (`DEX_palahound`) | F | `maneuveringjets` | `ManeuveringJetsDR` | `MaxCRFloor` | `ManeuveringJetsBoost` | unshielded jets frigate: DR while jets are on; the only automated pirate hull, so the max-CR floor its derelict counterpart gets; C jets top speed |
| Bailey (P) (`DEX_bailey_p`) | F | `fastmissileracks` | `FMRRegen` | `MissileRoFFluxLevel` | `FMRNoFlux` | fast missile racks with 4 missile mounts: missile ammo regen on use; C racks without flux |
| Bastillon (Ph) (`DEX_bastillon_P`) | D | `acausaldisruptor` | `QuantumDisruptorDuration` | `PhasedCRDegradation` |  | quantum disruptor on a phase destroyer: SMS Harbinger's pair (Delicate Machinery makes the CR one count); the system has no second mastery |
| Bastillon (P) (`DEX_bastillon2_p`) | D | `canister_flak` | `CanisterFlakWhileVenting` | `BallisticFireRateHullLevel` |  | canister flak on a ballistic destroyer: SMS Manticore (P)'s pair; the system has no second mastery |
| Beserker (P) (`DEX_berserker_p`) | D | `ammofeed` | `AAFRangeDamage` | `BallisticFireRateFluxLevel` |  | ammo feeder on a ballistic brawler (6 small, 2 medium ballistic): SMS Lasher's pair; the system has no second mastery |
| Barracks (P) (`DEX_barracks_p`) | C | `fastmissileracks` | `FMRFastReplacement` | `MinimumReplacementRate` | `FMRRegen` | fast missile racks on a 3-bay carrier: fighter replacement on use, as SMS Condor; replacement-rate floor; C missile ammo regen (7 missile mounts) |
| Silo (P) (`DEX_silo_p`) | C | `forgevats` | `MissileAutoforgeExtraCharge` | `MissileRoFFluxLevel` |  | missile autoforge on a missile cruiser: SMS Gryphon's A (its B, DEM, doesn't apply); missile rate of fire; the system has no second mastery |
| Rampart (P) (`DEX_rampart_p`) | C | `ammofeed` | `AAFRangeDamage` | `ArmorRepair` |  | ammo feeder on a 1000-armour ballistic line cruiser (9 small ballistic): ballistic damage and range; armour repair; the system has no second mastery |
| Battlement (P) (`DEX_battlement_p_core`) | Cap | `flarelauncher` | `FlareRegen` | `ShieldEfficiencyHardFlux` | `ReactiveFortressShield` | flare launcher (5 charges, no regen) on the controller: charges regenerate, as SMS Wayfarer; shield efficiency for the shielded controller and modules; C the modules' fortress shield (SMS Monitor's A) |

## Save compatibility

Based on how SMS stores choices, not on a dedicated test. SMS stores the chosen option per level as a letter. A save that had
picked "C" at max level on an affected hull before this pack was added will map that letter to
the new C (random). Respec if needed. The same goes for the pirate hulls when their entries are
added to a running campaign: their old random max-level options are replaced by the curated ones.

## Misc

<details>

<summary>AI usage disclaimer</summary>

Some or all of the assets in this mod were generated with AI tools:

* Code and data: Claude Opus 5.5

</details>
