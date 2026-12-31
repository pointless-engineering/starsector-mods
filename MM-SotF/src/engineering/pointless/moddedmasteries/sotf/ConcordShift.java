package engineering.pointless.moddedmasteries.sotf;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.combat.MutableShipStatsAPI;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.combat.ShipHullSpecAPI;
import com.fs.starfarer.api.combat.ShipSystemAPI;
import com.fs.starfarer.api.combat.ShipVariantAPI;

/**
 * Helpers for the effects keyed to Secrets of the Frontier's Concord Shift ({@code sotf_concordshift}),
 * the phase dive of Sierra's ships. On the Pledge and the Vow it is the ship system; SotF also has a
 * hull with it in the defense slot, so both places count. Nothing here links to SotF's classes: the
 * system is recognised by id only.
 */
final class ConcordShift {
    static final String SYSTEM_ID = "sotf_concordshift";
    /** strings.json category for this pack's effect texts. */
    static final String STRINGS = "pleng_mm_sotf";

    private ConcordShift() { }

    static boolean on(ShipHullSpecAPI spec) {
        return spec != null && (SYSTEM_ID.equals(spec.getShipSystemId()) || SYSTEM_ID.equals(spec.getShipDefenseId()));
    }

    static boolean on(MutableShipStatsAPI stats) {
        ShipVariantAPI v = stats == null ? null : stats.getVariant();
        return v != null && on(v.getHullSpec());
    }

    static boolean on(ShipAPI ship) {
        return ship != null && (is(ship.getSystem()) || is(ship.getPhaseCloak()));
    }

    /** The ship's Concord Shift, system slot first; null if it has none. */
    static ShipSystemAPI of(ShipAPI ship) {
        if (ship == null) return null;
        if (is(ship.getSystem())) return ship.getSystem();
        if (is(ship.getPhaseCloak())) return ship.getPhaseCloak();
        return null;
    }

    private static boolean is(ShipSystemAPI s) {
        return s != null && SYSTEM_ID.equals(s.getId());
    }

    static String text(String key) {
        return Global.getSettings().getString(STRINGS, key);
    }

    /** "25%" for 0.25. */
    static String percent(float fraction) {
        return Math.round(fraction * 100f) + "%";
    }
}
