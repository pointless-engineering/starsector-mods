package engineering.pointless.moddedmasteries.sotf;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.combat.CollisionClass;
import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.DamageType;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.combat.ShipHullSpecAPI;
import com.fs.starfarer.api.combat.ShipVariantAPI;
import com.fs.starfarer.api.combat.listeners.AdvanceableListener;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.util.Misc;
import shipmastery.mastery.BaseMasteryEffect;
import shipmastery.mastery.MasteryDescription;

import java.awt.Color;

/**
 * Overcharged Arcs: while the Shock Package is armed, the drone throws an extra shield-piercing arc at
 * an enemy ship every few seconds (combat time). The strength is the arc's energy damage; its EMP damage
 * is twice that. The arc goes to the second-nearest enemy ship in range, so it rarely doubles up on the
 * package's own arc (which takes the nearest target), or to the nearest when it is the only one.
 * Fighters, phased ships and wrecks are not targets. Curated only: no random selection.
 */
public class OverchargedArcs extends BaseMasteryEffect {
    static final float RANGE = 500f;
    static final float INTERVAL = 0.75f;
    static final float EMP_PER_DAMAGE = 2f;
    static final Color FRINGE = new Color(150, 90, 255, 255);
    static final Color CORE = new Color(235, 225, 255, 255);

    @Override
    public MasteryDescription getDescription(ShipVariantAPI selectedVariant, FleetMemberAPI selectedFleetMember) {
        float dmg = getStrength(selectedVariant);
        return MasteryDescription.init(ShockPackage.text("OverchargedArcs"))
                .params(Misc.getRoundedValueMaxOneAfterDecimal(INTERVAL), Math.round(RANGE), Math.round(dmg),
                        Math.round(dmg * EMP_PER_DAMAGE))
                .colors(Misc.getHighlightColor());
    }

    @Override
    public void addPostDescriptionSection(TooltipMakerAPI tooltip, ShipVariantAPI selectedVariant,
                                          FleetMemberAPI selectedFleetMember) {
        tooltip.addPara(ShockPackage.text("OverchargedArcsPost"), 0f);
    }

    @Override
    public void applyEffectsAfterShipCreation(ShipAPI ship) {
        if (!ShockPackage.on(ship) || ship.isFighter()) return;
        if (!ship.hasListenerOfClass(Arcs.class)) ship.addListener(new Arcs(ship, getStrength(ship)));
    }

    @Override
    public Float getSelectionWeight(ShipHullSpecAPI spec) {
        return null;
    }

    @Override
    public float getNPCWeight(FleetMemberAPI fm) {
        return 1f;
    }

    /** Fires the extra arcs while armed; removes itself once the drone is dead. */
    static final class Arcs implements AdvanceableListener {
        final ShipAPI ship;
        final float damage;
        float next = -1f;

        Arcs(ShipAPI ship, float damage) {
            this.ship = ship;
            this.damage = damage;
        }

        @Override
        public void advance(float amount) {
            if (!ship.isAlive() || ship.isHulk()) {
                ship.removeListener(this);
                return;
            }
            if (!ShockPackage.armed(ship)) return;
            float now = ShockPackage.now();
            if (next < 0f) next = now + INTERVAL;
            if (now < next) return;
            next = now + INTERVAL;
            CombatEngineAPI engine = Global.getCombatEngine();
            ShipAPI target = pick(engine);
            if (target == null) return;
            engine.spawnEmpArcPierceShields(ship, ship.getLocation(), ship, target, DamageType.ENERGY, damage,
                    damage * EMP_PER_DAMAGE, 100000f, "tachyon_lance_emp_impact", 12f, FRINGE, CORE);
        }

        /** The second-nearest enemy ship within range, edge to edge; the nearest if it is the only one. */
        ShipAPI pick(CombatEngineAPI engine) {
            ShipAPI first = null, second = null;
            float d1 = Float.MAX_VALUE, d2 = Float.MAX_VALUE;
            for (ShipAPI t : engine.getShips()) {
                if (t.isFighter() || t.isHulk() || !t.isAlive() || t.isPhased()) continue;
                if (t.getOwner() == ship.getOwner() || t.getOwner() == 100) continue;
                if (t.getCollisionClass() == CollisionClass.NONE) continue;
                float d = Misc.getDistance(ship.getLocation(), t.getLocation()) - Misc.getTargetingRadius(ship.getLocation(), t, false);
                if (d > RANGE) continue;
                if (d < d1) {
                    second = first;
                    d2 = d1;
                    first = t;
                    d1 = d;
                } else if (d < d2) {
                    second = t;
                    d2 = d;
                }
            }
            return second != null ? second : first;
        }
    }
}
