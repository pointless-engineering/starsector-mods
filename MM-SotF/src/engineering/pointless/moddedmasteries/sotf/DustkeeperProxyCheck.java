package engineering.pointless.moddedmasteries.sotf;

import engineering.pointless.moddedmasteries.TaggedHullPresetCheck;

/**
 * Matches Dustkeeper "proxy" drones: automated hulls tagged {@code sotf_dustkeeper_aux}. Secrets
 * of the Frontier defines the tag; DEX Derelict Accessories' proxies carry it too, so they get
 * this preset as well. Stations aren't excluded. Same priority as SMS's own derelict_drone
 * preset. Hulls with an explicit entry in mastery_assignments.json still override the levels
 * they set.
 */
public class DustkeeperProxyCheck extends TaggedHullPresetCheck {
    public DustkeeperProxyCheck() {
        super("sotf_dustkeeper_aux", DERELICT_DRONE_SCORE);
        requireBuiltInAutomated();
    }
}
