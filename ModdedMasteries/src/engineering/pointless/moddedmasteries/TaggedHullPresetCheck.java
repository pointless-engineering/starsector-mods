package engineering.pointless.moddedmasteries;

import com.fs.starfarer.api.combat.ShipHullSpecAPI;
import com.fs.starfarer.api.impl.campaign.ids.HullMods;
import shipmastery.mastery.preset.PresetCheckScript;

/**
 * A Ship Mastery System preset check that matches hulls by tag.
 *
 * <p>SMS creates each {@code presetCheckScript} named in {@code mastery_presets.json} through its
 * no-arg constructor ({@code ShipMastery.initMasteries}), so a pack configures this class from a
 * subclass's no-arg constructor:
 *
 * <pre>{@code
 * public class DustkeeperProxyCheck extends TaggedHullPresetCheck {
 *     public DustkeeperProxyCheck() {
 *         super("sotf_dustkeeper_aux", DERELICT_DRONE_SCORE);
 *         requireBuiltInAutomated();
 *     }
 * }
 * }</pre>
 *
 * <p>SMS gives each hull the preset whose check returns the highest score; a score of 0 means
 * the preset doesn't apply. Explicit entries in {@code mastery_assignments.json} still override
 * the levels they set.
 */
public abstract class TaggedHullPresetCheck implements PresetCheckScript {
    /**
     * The score of SMS's own {@code derelict_drone} preset ({@code DerelictDroneCheck}). Matching
     * it gives automated drones the same priority as derelicts, above SMS's logistics presets
     * (score 1), so a drone freighter still gets the drone preset.
     */
    public static final float DERELICT_DRONE_SCORE = 3f;

    private final String tag;
    private final float score;
    private boolean requireBuiltInAutomated;
    private boolean excludeStations;

    /**
     * @param tag the hull tag a hull must have
     * @param score the score returned for a matching hull; must be greater than 0
     */
    protected TaggedHullPresetCheck(String tag, float score) {
        if (tag == null || tag.isEmpty()) {
            throw new IllegalArgumentException("tag must be non-empty");
        }
        if (!(score > 0f)) {
            throw new IllegalArgumentException("score must be greater than 0, got " + score);
        }
        this.tag = tag;
        this.score = score;
    }

    /**
     * Matches only hulls with {@code automated} as a built-in hullmod, as SMS's own derelict
     * check does. A tag can also be on crewed hulls, which should keep their normal presets.
     */
    protected final void requireBuiltInAutomated() {
        requireBuiltInAutomated = true;
    }

    /** Doesn't match station hulls (ship type hint {@code STATION}). */
    protected final void excludeStations() {
        excludeStations = true;
    }

    @Override
    public final float computeScore(ShipHullSpecAPI spec) {
        if (!spec.hasTag(tag)) return 0f;
        if (requireBuiltInAutomated && !spec.isBuiltInMod(HullMods.AUTOMATED)) return 0f;
        if (excludeStations && spec.getHints().contains(ShipHullSpecAPI.ShipTypeHints.STATION)) return 0f;
        return score;
    }
}
