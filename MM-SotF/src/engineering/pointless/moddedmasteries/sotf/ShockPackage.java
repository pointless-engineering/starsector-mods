package engineering.pointless.moddedmasteries.sotf;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.combat.CollisionClass;
import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.DamageType;
import com.fs.starfarer.api.combat.DamagingProjectileAPI;
import com.fs.starfarer.api.combat.MutableShipStatsAPI;
import com.fs.starfarer.api.combat.MutableStat;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.combat.ShipHullSpecAPI;
import com.fs.starfarer.api.combat.ShipVariantAPI;
import com.fs.starfarer.api.loading.DamagingExplosionSpec;

/**
 * Helpers for the effects keyed to Secrets of the Frontier's Shock Package ({@code sotf_aux_shock}),
 * the built-in hullmod of the Picket (PROX) drone that arms itself, charges and detonates. Nothing here
 * links to SotF's classes: the hullmod is recognised by id, the armed state by the modifier SotF's
 * script puts on the ship's EMP damage taken (keyed by the hullmod id), and the detonation by its
 * explosion (an energy blast that also hits allies, whose source is the drone).
 */
final class ShockPackage {
    static final String HULLMOD_ID = "sotf_aux_shock";

    private ShockPackage() { }

    static boolean on(ShipHullSpecAPI spec) {
        return spec != null && spec.getBuiltInMods() != null && spec.getBuiltInMods().contains(HULLMOD_ID);
    }

    static boolean on(MutableShipStatsAPI stats) {
        ShipVariantAPI v = stats == null ? null : stats.getVariant();
        return v != null && (v.hasHullMod(HULLMOD_ID) || on(v.getHullSpec()));
    }

    static boolean on(ShipAPI ship) {
        return ship != null && ship.getVariant() != null && ship.getVariant().hasHullMod(HULLMOD_ID);
    }

    /**
     * Whether the package is armed. SotF's modifier stays on the wreck after the detonation, so a ship
     * that isn't alive never counts as armed.
     */
    static boolean armed(ShipAPI ship) {
        if (ship == null || !ship.isAlive() || ship.isHulk()) return false;
        MutableStat emp = ship.getMutableStats().getEmpDamageTakenMult();
        return emp.getMultMods().containsKey(HULLMOD_ID) || emp.getPercentMods().containsKey(HULLMOD_ID)
                || emp.getFlatMods().containsKey(HULLMOD_ID);
    }

    /**
     * Whether a damage modifier's {@code param} is the detonation of {@code drone}: an explosion whose
     * source is the drone, dealing energy damage and able to hit friendly ships. The drone's ordinary
     * death explosion (high explosive, hits ships of the other side only) doesn't match.
     */
    static boolean isDetonation(Object param, ShipAPI drone) {
        if (!(param instanceof DamagingProjectileAPI p) || p.getSource() != drone) return false;
        DamagingExplosionSpec spec = p.getExplosionSpecIfExplosion();
        return spec != null && spec.getDamageType() == DamageType.ENERGY && spec.getCollisionClass() == CollisionClass.MISSILE_FF;
    }

    /** A live, non-fighter ship of the side opposite to the drone's original side. */
    static boolean isEnemyShip(Object target, ShipAPI drone) {
        return target instanceof ShipAPI t && !t.isFighter() && t.isAlive() && !t.isHulk()
                && t.getOwner() != 100 && t.getOriginalOwner() != drone.getOriginalOwner();
    }

    /** Combat seconds since the battle began (not the ship's own time, which can run faster). */
    static float now() {
        CombatEngineAPI engine = Global.getCombatEngine();
        return engine == null ? 0f : engine.getTotalElapsedTime(false);
    }

    static String text(String key) {
        return Global.getSettings().getString(ConcordShift.STRINGS, key);
    }
}
