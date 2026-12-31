package engineering.pointless.moddedmasteries.sotf;

import com.fs.starfarer.api.combat.CombatEntityAPI;
import com.fs.starfarer.api.combat.DamageAPI;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.combat.ShipHullSpecAPI;
import com.fs.starfarer.api.combat.ShipVariantAPI;
import com.fs.starfarer.api.combat.listeners.DamageDealtModifier;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.util.Misc;
import org.lwjgl.util.vector.Vector2f;
import shipmastery.mastery.BaseMasteryEffect;
import shipmastery.mastery.MasteryDescription;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

/**
 * Shaped Charge: every enemy ship the drone's detonation hits also gains a share of its maximum flux as
 * hard flux (the strength, a fraction), on top of what the detonation itself adds. The detonation is
 * recognised as it hits (a damage-dealt modifier on the drone, which the engine runs for the drone's
 * explosion even though the drone is dead by then), so exactly the ships the blast reaches are affected:
 * those in its radius that aren't phased. Allies are untouched. Curated only: no random selection.
 */
public class ShapedCharge extends BaseMasteryEffect {

    @Override
    public MasteryDescription getDescription(ShipVariantAPI selectedVariant, FleetMemberAPI selectedFleetMember) {
        return MasteryDescription.init(ShockPackage.text("ShapedCharge"))
                .params(ConcordShift.percent(getStrength(selectedVariant)))
                .colors(Misc.getHighlightColor());
    }

    @Override
    public void addPostDescriptionSection(TooltipMakerAPI tooltip, ShipVariantAPI selectedVariant,
                                          FleetMemberAPI selectedFleetMember) {
        tooltip.addPara(ShockPackage.text("ShapedChargePost"), 0f);
    }

    @Override
    public void applyEffectsAfterShipCreation(ShipAPI ship) {
        if (!ShockPackage.on(ship) || ship.isFighter()) return;
        if (!ship.hasListenerOfClass(Charge.class)) ship.addListener(new Charge(ship, getStrength(ship)));
    }

    @Override
    public Float getSelectionWeight(ShipHullSpecAPI spec) {
        return null;
    }

    @Override
    public float getNPCWeight(FleetMemberAPI fm) {
        return 1f;
    }

    /** Adds the hard flux once per enemy ship the detonation hits. Changes no damage. */
    static final class Charge implements DamageDealtModifier {
        final ShipAPI ship;
        final float fraction;
        final Set<ShipAPI> done = Collections.newSetFromMap(new IdentityHashMap<>());

        Charge(ShipAPI ship, float fraction) {
            this.ship = ship;
            this.fraction = fraction;
        }

        @Override
        public String modifyDamageDealt(Object param, CombatEntityAPI target, DamageAPI damage, Vector2f point, boolean shieldHit) {
            if (!ShockPackage.isDetonation(param, ship) || !ShockPackage.isEnemyShip(target, ship)) return null;
            ShipAPI t = (ShipAPI) target;
            if (!done.add(t)) return null;
            t.getFluxTracker().increaseFlux(t.getMaxFlux() * fraction, true);
            return null;
        }
    }
}
