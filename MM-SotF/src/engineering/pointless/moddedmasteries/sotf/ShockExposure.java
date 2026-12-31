package engineering.pointless.moddedmasteries.sotf;

import com.fs.starfarer.api.combat.CombatEntityAPI;
import com.fs.starfarer.api.combat.DamageAPI;
import com.fs.starfarer.api.combat.MutableShipStatsAPI;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.combat.ShipHullSpecAPI;
import com.fs.starfarer.api.combat.ShipVariantAPI;
import com.fs.starfarer.api.combat.listeners.AdvanceableListener;
import com.fs.starfarer.api.combat.listeners.DamageDealtModifier;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.util.Misc;
import org.lwjgl.util.vector.Vector2f;
import shipmastery.mastery.BaseMasteryEffect;
import shipmastery.mastery.MasteryDescription;

/**
 * Shock Exposure: every enemy ship the drone's detonation hits takes more damage (the strength, a
 * fraction, on shield, armor and hull damage) for a few seconds of combat time. The detonation is
 * recognised as it hits (a damage-dealt modifier on the drone); the exposed ship gets a small listener
 * that holds the modifier and removes it, and itself, when the time is up or the ship dies. A second
 * detonation restarts the timer; it doesn't stack. Curated only: no random selection.
 */
public class ShockExposure extends BaseMasteryEffect {
    static final float SECONDS = 6f;

    @Override
    public MasteryDescription getDescription(ShipVariantAPI selectedVariant, FleetMemberAPI selectedFleetMember) {
        return MasteryDescription.init(ShockPackage.text("ShockExposure"))
                .params(ConcordShift.percent(getStrength(selectedVariant)), Misc.getRoundedValueMaxOneAfterDecimal(SECONDS))
                .colors(Misc.getHighlightColor());
    }

    @Override
    public void addPostDescriptionSection(TooltipMakerAPI tooltip, ShipVariantAPI selectedVariant,
                                          FleetMemberAPI selectedFleetMember) {
        tooltip.addPara(ShockPackage.text("ShockExposurePost"), 0f);
    }

    @Override
    public void applyEffectsAfterShipCreation(ShipAPI ship) {
        if (!ShockPackage.on(ship) || ship.isFighter()) return;
        if (!ship.hasListenerOfClass(Trigger.class)) ship.addListener(new Trigger(ship, id, getStrength(ship)));
    }

    @Override
    public Float getSelectionWeight(ShipHullSpecAPI spec) {
        return null;
    }

    @Override
    public float getNPCWeight(FleetMemberAPI fm) {
        return 1f;
    }

    /** On the drone: exposes each enemy ship its detonation hits. Changes no damage itself. */
    static final class Trigger implements DamageDealtModifier {
        final ShipAPI ship;
        final String key;
        final float bonus;

        Trigger(ShipAPI ship, String key, float bonus) {
            this.ship = ship;
            this.key = key;
            this.bonus = bonus;
        }

        @Override
        public String modifyDamageDealt(Object param, CombatEntityAPI target, DamageAPI damage, Vector2f point, boolean shieldHit) {
            if (!ShockPackage.isDetonation(param, ship) || !ShockPackage.isEnemyShip(target, ship)) return null;
            expose((ShipAPI) target, key, bonus, ShockPackage.now() + SECONDS);
            return null;
        }
    }

    static void expose(ShipAPI t, String key, float bonus, float until) {
        for (Exposed e : t.getListeners(Exposed.class)) {
            if (e.key.equals(key)) {
                e.until = Math.max(e.until, until);
                return;
            }
        }
        Exposed e = new Exposed(t, key, bonus, until);
        e.set(true);
        t.addListener(e);
    }

    /** On the exposed ship: holds the damage-taken modifiers until the time is up. */
    static final class Exposed implements AdvanceableListener {
        final ShipAPI ship;
        final String key;
        final float mult;
        float until;

        Exposed(ShipAPI ship, String key, float bonus, float until) {
            this.ship = ship;
            this.key = key;
            this.mult = 1f + bonus;
            this.until = until;
        }

        @Override
        public void advance(float amount) {
            if (ShockPackage.now() < until && ship.isAlive() && !ship.isHulk()) return;
            set(false);
            ship.removeListener(this);
        }

        void set(boolean on) {
            MutableShipStatsAPI s = ship.getMutableStats();
            if (on) {
                s.getShieldDamageTakenMult().modifyMult(key, mult);
                s.getArmorDamageTakenMult().modifyMult(key, mult);
                s.getHullDamageTakenMult().modifyMult(key, mult);
            } else {
                s.getShieldDamageTakenMult().unmodify(key);
                s.getArmorDamageTakenMult().unmodify(key);
                s.getHullDamageTakenMult().unmodify(key);
            }
        }
    }
}
