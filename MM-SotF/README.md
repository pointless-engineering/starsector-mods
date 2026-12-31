# Modded Masteries: Secrets of the Frontier

A [Ship Mastery System](https://github.com/qcwxezda/Starsector-Ship-Mastery-System) addon that
gives Secrets of the Frontier's Dustkeeper hulls and Sierra's two ships curated capstones (max
mastery level), and the Picket (PROX) drone a fixed tree built around its self-destruct charge.

## Requirements

* Starsector 0.98.5a-RC10.
* Ship Mastery System 2.1.1 (and its own requirements).
* Modded Masteries (the shared core).

Works with Secrets of the Frontier, and does nothing without it: entries for hulls that aren't
loaded are ignored. Also works with DEX Derelict Accessories, whose Dustkeeper proxy drones
carry SotF's proxy tag and so get this pack's proxy preset (A floor, B and C random). With
**Modded Masteries: DEX** also enabled, those DEX proxies get a curated B option as well.

## What it does

| Hulls | Detection | Capstone |
|---|---|---|
| Dustkeeper proxy drones, tag `sotf_dustkeeper_aux` (9 from SotF; DEX Derelict Accessories' proxies too) | preset `pleng_mm_sotf_dustkeeper_proxy` via `engineering.pointless.moddedmasteries.sotf.DustkeeperProxyCheck` + per-hull entries for the 9 SotF proxies | choose **A** `MaxCRFloor` (volume) / **B** curated ship-system mastery (quality) / **C** random tier-4 (the Picket (PROX) has a fixed tree instead, below) |
| SotF bespoke Dustkeeper droneships (tag `sotf_dustkeeper`) | per-hull entries | curated A/B pair, **no** floor (below) |

Bespoke droneship capstones (Remnant-style pairs; all verified to function on that hull):

| Hull | A | B |
|---|---|---|
| Doxology | `HullThresholdDR` | `SystemRegenOnKill`. Breach Warp is cooldown-based (18 s), so each kill of a non-fighter cuts 15 s off the remaining cooldown |
| Repose | `ManeuveringJetsDR` | `ManeuveringJetsBoost` (+30 su/s top speed while jets active) |
| Polychronios | `ECMPackageBoost` (its ECM is built in) | `HullThresholdDR` |
| Respite | `TemporalShellCRDegradation` | `HullThresholdDR` |
| Anapausis | `SystemRegenOnKill`. Temporal Accelerator has charges (3, regen 0.125/s), so a cruiser-or-larger kill refunds ~1.9 charges | `HullThresholdDR` |
| Anamnesis | `ArmorRepair` (1600 armor) | `HullThresholdDR` |

Repose also offers **C** `ManeuveringJetsMobility` (faster acceleration and turning while the jets
are on; SMS's Conquest pick), the third jets mastery.

Respite, Anapausis and Anamnesis also offer **C** `OperationsCenterBoost`, for their built-in
Operations Centers. It is only useful when the player pilots the ship. Vanilla Operations Center
applies only on the player's ship (or the fleet commander's), and SMS's flagship tracker uses
`engine.getPlayerShip()` for the player. Normally automated ships can't be player-piloted, but
Second-in-Command's Automation XO skill **Neural Junction** allows it: it makes the player the
fleet member's captain via a pseudo-AI-core. The boost then takes the same code path as on any
manned flagship. Without SiC/Neural Junction, option C does nothing.

- B options are chosen by the hull's primary ship system (e.g. ammo feeder → `AAFRangeDamage`,
  burn drive → `BurnDriveDR`, missile racks → `FMRRegen`). The table is in
  `data/shipmastery/mastery_assignments.json`. Proxies without an entry (SotF proxies added
  later, or DEX proxies without Modded Masteries: DEX) get A floor / B random / C random from
  the preset.
- SMS's random C never duplicates A or B (it skips effects already on that level and unique
  effects anywhere on the hull).
- Levels 1–6 are unchanged (SMS `_DEFAULT_`). SMS's random mode ignores all of this.

## The Picket (PROX)

The Picket (PROX) is a 3 DP drone with no shield, no flux dissipation and no venting; its built-in
Shock Package arms it when it is hit below 85% hull or passes 95% flux, then it charges, arcs at
nearby enemies and finally detonates in a 300 su energy blast that hits allies too. Most random
masteries do nothing on such a hull, so it gets a **fixed tree**: every level is set here, except
levels 2 and 5, which keep SMS's S-mod capacity. Options marked in bold are this pack's own effects;
they work only on ships with the Shock Package and never appear in random trees.

| Level | A | B | C | Why |
|---|---|---|---|---|
| 1 | `SpeedHullLevel`: up to +15% top speed as hull falls | `ManeuveringJetsBoost`: more top speed while the jets are on | `ManeuveringJetsMobility`: faster acceleration and turning while the jets are on | Getting there: the drone's own arcs wear its hull down while it closes, which feeds `SpeedHullLevel`; the jets are its ship system |
| 2 | SMS's S-mod capacity | | | |
| 3 | **Proximity Fuse**: arms at once when an enemy ship is within 450 su ahead (±30° of its heading); only while the AI flies it | `HullThresholdDR`: 90% less armor and hull damage for 2.5 s when hull first falls to 50% | | Arming: arm on approach instead of waiting to be shot, or last longer once armed (the drone arms at 85% hull, so the 50% threshold lands in the armed phase) |
| 4 | **Overcharged Arcs**: while armed, an extra arc every 0.75 s at the second-nearest enemy ship within 500 su (150 energy, 300 EMP, through shields) | `ManeuveringJetsDR`: less damage taken while the jets are on | | The armed phase: more arcs, or a sturdier run in |
| 5 | SMS's S-mod capacity | | | |
| 6 | **Shaped Charge**: enemy ships hit by the detonation gain 15% of their maximum flux as hard flux | **IFF Damping**: allies hit by the detonation take 75% less damage, and 75% of the flux it adds to them drains away on the next frame | | The blast: hit the enemy harder, or stop hurting your own line |
| 7, max (`sotf_picket_aux`) | `MaxCRFloor` | **Shock Exposure**: enemy ships hit by the detonation take 20% more damage (shield, armor, hull) for 6 s | | Capstone: A keeps the proxies' max-CR floor (volume); B turns each blast into an opener for the main line |

The jets options at level 1 are tier-4 effects on a level that would normally roll tier 1; tiers
don't apply to a fixed tree, and on a 3 DP drone they are cheap. SotF's own numbers (arming
thresholds, arc and blast damage) are never changed: every effect adds to them, so enemy Pickets
are unaffected.

## Sierra's ships

Sierra's **Pledge** and **Vow** get curated capstones built around Concord Shift, their phase dive
(levels 1–6 stay on SMS's random tree). The two hulls have separate trees. Options B and C are this
pack's own effects; they work only on ships whose system is Concord Shift, never appear in random
trees, and are rarely picked for NPC fleets. Concord Shift only works with Sierra as the captain, so
these options do nothing on a ship without her.

| Hull | A | B | C |
|---|---|---|---|
| Pledge | `SystemRegenOnKill`. Concord Shift has charges (3 with Sierra, regenerating 0.15 per second), so killing a destroyer or larger refunds 15 s of regeneration: 2.25 charges | **Extra Charge**: +1 Concord Shift charge, ready from the start (4 with Sierra) | **Deeper Concord**: the time-flow bonus while phased is 25% greater (Concord Shift's 3x becomes 3.5x; Sierra's Concord adds its own x1.1 on top) |
| Vow | `PhasedArmorRepair`: armor repairs while phased, at the cost of 25% less phase time-flow bonus (3x becomes 2.5x) | **Emergence Strike**: +20% weapon damage for 2 s after each exit from phase | **Deeper Concord** (as for the Pledge) |

## Save compatibility

Based on how SMS stores choices, not on a dedicated test. SMS stores the chosen option per level as a letter. A save that had
picked "C" at max level on an affected hull before this pack was added will map that letter to
the new C (random). Respec if needed. The Picket (PROX)'s levels 1, 3, 4 and 6 were random before
its fixed tree, so letters picked there now name the fixed options.

## Misc

<details>

<summary>AI usage disclaimer</summary>

Some or all of the assets in this mod were generated with AI tools:

* Code and data: Claude Opus 5.5 and 5.6

</details>
