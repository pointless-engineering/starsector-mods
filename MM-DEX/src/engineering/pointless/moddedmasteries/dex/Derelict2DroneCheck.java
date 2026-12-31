package engineering.pointless.moddedmasteries.dex;

import engineering.pointless.moddedmasteries.TaggedHullPresetCheck;

/**
 * Matches Domain Explorarium Expansion's automated derelicts, which are tagged "derelict_2"
 * instead of "derelict" (the tag SMS's DerelictDroneCheck requires). Stations are excluded.
 * Same priority as SMS's derelict_drone preset, so derelict freighters keep the floor over
 * logistics presets (score 1), exactly as tagged derelicts do.
 */
public class Derelict2DroneCheck extends TaggedHullPresetCheck {
    public Derelict2DroneCheck() {
        super("derelict_2", DERELICT_DRONE_SCORE);
        requireBuiltInAutomated();
        excludeStations();
    }
}
