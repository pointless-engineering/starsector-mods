package engineering.pointless.moddedmasteries.sotf;

import com.fs.starfarer.api.combat.CombatEntityAPI;
import com.fs.starfarer.api.combat.DamageAPI;
import com.fs.starfarer.api.combat.FluxTrackerAPI;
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

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * IFF Damping: the drone's detonation spares its own side. Allied ships it hits take less damage (the
 * strength, a fraction), and the same fraction of the flux the detonation adds to them is drained again
 * on the next frame. The damage cut is a damage-dealt modifier on the drone, matched to its own
 * detonation (the engine runs the source ship's dealt modifiers, and the dead drone is still the
 * explosion's source). The flux isn't damage: SotF adds it right after the hit, so the modifier notes
 * each ally's flux before the hit, and the drone's listener (which keeps running on the wreck) takes back
 * the share of what was added, soft and hard separately, never more than the detonation's own flux
 * (30% of the ally's maximum, half of it hard). Flux the ally gained otherwise in that frame can't be
 * told apart. The listener removes itself shortly after the detonation. Curated only: no random selection.
 */
public class IFFDamping extends BaseMasteryEffect {
    /** SotF's detonation adds this share of a ship's maximum flux, half soft and half hard. */
    static final float DETONATION_FLUX = 0.3f;
    /** How long after the drone's death the listener stays, in combat seconds. */
    static final float LINGER = 1.5f;

    @Override
    public MasteryDescription getDescription(ShipVariantAPI selectedVariant, FleetMemberAPI selectedFleetMember) {
        String p = ConcordShift.percent(getStrength(selectedVariant));
        return MasteryDescription.init(ShockPackage.text("IFFDamping"))
                .params(p, p)
                .colors(Misc.getHighlightColor());
    }

    @Override
    public void addPostDescriptionSection(TooltipMakerAPI tooltip, ShipVariantAPI selectedVariant,
                                          FleetMemberAPI selectedFleetMember) {
        tooltip.addPara(ShockPackage.text("IFFDampingPost"), 0f);
    }

    @Override
    public void applyEffectsAfterShipCreation(ShipAPI ship) {
        if (!ShockPackage.on(ship) || ship.isFighter()) return;
        if (!ship.hasListenerOfClass(Damper.class)) ship.addListener(new Damper(ship, id, getStrength(ship)));
    }

    @Override
    public Float getSelectionWeight(ShipHullSpecAPI spec) {
        return null;
    }

    @Override
    public float getNPCWeight(FleetMemberAPI fm) {
        return 1f;
    }

    static final class Damper implements DamageDealtModifier, AdvanceableListener {
        final ShipAPI ship;
        final String key;
        final float fraction;
        /** Allies hit, with {soft, hard} flux just before the hit; null once refunded. */
        final Map<ShipAPI, float[]> hit = new IdentityHashMap<>();
        float deadAt = -1f;

        Damper(ShipAPI ship, String key, float fraction) {
            this.ship = ship;
            this.key = key;
            this.fraction = Math.max(0f, Math.min(1f, fraction));
        }

        @Override
        public String modifyDamageDealt(Object param, CombatEntityAPI target, DamageAPI damage, Vector2f point, boolean shieldHit) {
            if (!(target instanceof ShipAPI t) || t == ship || !ShockPackage.isDetonation(param, ship)) return null;
            if (t.getOriginalOwner() != ship.getOriginalOwner()) return null;
            if (!hit.containsKey(t)) {
                FluxTrackerAPI f = t.getFluxTracker();
                hit.put(t, new float[] {f.getCurrFlux() - f.getHardFlux(), f.getHardFlux()});
            }
            damage.getModifier().modifyMult(key, 1f - fraction);
            return key;
        }

        @Override
        public void advance(float amount) {
            if (ship.isAlive() && !ship.isHulk()) return;
            float now = ShockPackage.now();
            if (deadAt < 0f) deadAt = now;
            for (Map.Entry<ShipAPI, float[]> e : hit.entrySet()) {
                float[] before = e.getValue();
                if (before == null) continue;
                e.setValue(null);
                refund(e.getKey(), before);
            }
            if (now - deadAt > LINGER) ship.removeListener(this);
        }

        void refund(ShipAPI t, float[] before) {
            if (!t.isAlive() || t.isHulk()) return;
            FluxTrackerAPI f = t.getFluxTracker();
            float cap = t.getMaxFlux() * DETONATION_FLUX * 0.5f;
            float hard = f.getHardFlux(), soft = f.getCurrFlux() - hard;
            float backHard = fraction * Math.min(cap, Math.max(0f, hard - before[1]));
            float backSoft = fraction * Math.min(cap, Math.max(0f, soft - before[0]));
            if (backHard <= 0f && backSoft <= 0f) return;
            f.setHardFlux(hard - backHard);
            f.setCurrFlux(hard - backHard + soft - backSoft);
        }
    }
}
