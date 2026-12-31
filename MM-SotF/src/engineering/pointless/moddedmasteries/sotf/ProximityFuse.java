package engineering.pointless.moddedmasteries.sotf;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.combat.CollisionClass;
import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.FluxTrackerAPI;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.combat.ShipHullSpecAPI;
import com.fs.starfarer.api.combat.ShipVariantAPI;
import com.fs.starfarer.api.combat.listeners.AdvanceableListener;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.util.Misc;
import shipmastery.mastery.BaseMasteryEffect;
import shipmastery.mastery.MasteryDescription;

/**
 * Proximity Fuse: an AI-flown drone with the Shock Package arms itself as soon as an enemy ship is close
 * in front of it, instead of waiting to be hit or to fill its flux by firing. The strength is the range,
 * edge to edge, in su. Arming is triggered by raising the drone's flux just past the level at which SotF's
 * own script arms it; nothing of SotF's is changed. An armed drone can only drive straight ahead, so the
 * enemy must be within a cone around the drone's heading. A drone the player flies is left alone.
 * Curated only: no random selection.
 */
public class ProximityFuse extends BaseMasteryEffect {
    static final float HALF_ANGLE = 30f;
    static final float FLUX_LEVEL = 0.96f;
    static final float CHECK_SECONDS = 0.1f;

    @Override
    public MasteryDescription getDescription(ShipVariantAPI selectedVariant, FleetMemberAPI selectedFleetMember) {
        return MasteryDescription.init(ShockPackage.text("ProximityFuse"))
                .params(Math.round(getStrength(selectedVariant)), Math.round(HALF_ANGLE) + "°")
                .colors(Misc.getHighlightColor());
    }

    @Override
    public void addPostDescriptionSection(TooltipMakerAPI tooltip, ShipVariantAPI selectedVariant,
                                          FleetMemberAPI selectedFleetMember) {
        tooltip.addPara(ShockPackage.text("ProximityFusePost"), 0f);
    }

    @Override
    public void applyEffectsAfterShipCreation(ShipAPI ship) {
        if (!ShockPackage.on(ship) || ship.isFighter()) return;
        if (!ship.hasListenerOfClass(Fuse.class)) ship.addListener(new Fuse(ship, getStrength(ship)));
    }

    @Override
    public Float getSelectionWeight(ShipHullSpecAPI spec) {
        return null;
    }

    @Override
    public float getNPCWeight(FleetMemberAPI fm) {
        return 1f;
    }

    /** Watches for an enemy ship in the cone ahead; once it fires (or the drone arms or dies) it removes itself. */
    static final class Fuse implements AdvanceableListener {
        final ShipAPI ship;
        final float range;
        float nextCheck;

        Fuse(ShipAPI ship, float range) {
            this.ship = ship;
            this.range = range;
        }

        @Override
        public void advance(float amount) {
            if (!ship.isAlive() || ship.isHulk() || ShockPackage.armed(ship)) {
                ship.removeListener(this);
                return;
            }
            float now = ShockPackage.now();
            if (now < nextCheck) return;
            nextCheck = now + CHECK_SECONDS;
            CombatEngineAPI engine = Global.getCombatEngine();
            if (engine == null) return;
            // The player keeps control of a drone they fly; with autopilot on, the AI flies it.
            if (ship == engine.getPlayerShip() && !engine.isUIAutopilotOn()) return;
            if (!enemyAhead(engine)) return;
            FluxTrackerAPI f = ship.getFluxTracker();
            float want = f.getMaxFlux() * FLUX_LEVEL;
            if (f.getCurrFlux() < want) f.setCurrFlux(want);
            ship.removeListener(this);
        }

        boolean enemyAhead(CombatEngineAPI engine) {
            for (ShipAPI t : engine.getShips()) {
                if (t.isFighter() || t.isHulk() || !t.isAlive() || t.isPhased()) continue;
                if (t.getOwner() == ship.getOwner() || t.getOwner() == 100) continue;
                if (t.getCollisionClass() == CollisionClass.NONE) continue;
                float gap = Misc.getDistance(ship.getLocation(), t.getLocation())
                        - Misc.getTargetingRadius(ship.getLocation(), t, false)
                        - Misc.getTargetingRadius(t.getLocation(), ship, false);
                if (gap > range) continue;
                float bearing = Misc.getAngleInDegrees(ship.getLocation(), t.getLocation());
                if (Misc.getAngleDiff(ship.getFacing(), bearing) <= HALF_ANGLE) return true;
            }
            return false;
        }
    }
}
