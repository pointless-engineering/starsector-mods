package engineering.pointless.moddedmasteries.sotf;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.MutableShipStatsAPI;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.combat.ShipHullSpecAPI;
import com.fs.starfarer.api.combat.ShipSystemAPI;
import com.fs.starfarer.api.combat.ShipVariantAPI;
import com.fs.starfarer.api.combat.listeners.AdvanceableListener;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.util.Misc;
import shipmastery.mastery.BaseMasteryEffect;
import shipmastery.mastery.MasteryDescription;

/**
 * Emergence Strike: for a few seconds after the ship leaves Concord Shift's phase, its weapons deal
 * more damage (the strength, a fraction, on ballistic, energy and missile weapon damage). A listener
 * watches the ship's phased state; each exit from phase starts the window again. The window is
 * counted in combat time, not the ship's (faster) own time. Only on ships
 * whose system (or defense system) is Concord Shift. Curated only: no random selection.
 */
public class EmergenceStrike extends BaseMasteryEffect {
    static final float WINDOW_SECONDS = 2f;

    @Override
    public MasteryDescription getDescription(ShipVariantAPI selectedVariant, FleetMemberAPI selectedFleetMember) {
        return MasteryDescription.init(ConcordShift.text("EmergenceStrike"))
                .params(Misc.getRoundedValueMaxOneAfterDecimal(WINDOW_SECONDS), ConcordShift.percent(getStrength(selectedVariant)))
                .colors(Misc.getHighlightColor());
    }

    @Override
    public void addPostDescriptionSection(TooltipMakerAPI tooltip, ShipVariantAPI selectedVariant,
                                          FleetMemberAPI selectedFleetMember) {
        tooltip.addPara(ConcordShift.text("EmergenceStrikePost"), 0f);
    }

    @Override
    public void applyEffectsAfterShipCreation(ShipAPI ship) {
        if (!ConcordShift.on(ship)) return;
        if (!ship.hasListenerOfClass(Window.class)) {
            ship.addListener(new Window(ship, id, getStrength(ship)));
        }
    }

    @Override
    public Float getSelectionWeight(ShipHullSpecAPI spec) {
        return null;
    }

    @Override
    public float getNPCWeight(FleetMemberAPI fm) {
        return 0.25f;
    }

    /** Opens the damage window when the ship stops being phased, and closes it when time runs out. */
    static final class Window implements AdvanceableListener {
        final ShipAPI ship;
        final String key;
        final float bonusPercent;
        boolean wasPhased, applied;
        float left;

        Window(ShipAPI ship, String key, float strength) {
            this.ship = ship;
            this.key = key;
            this.bonusPercent = strength * 100f;
        }

        @Override
        public void advance(float amount) {
            boolean phased = ship.isPhased();
            if (wasPhased && !phased && ship.isAlive()) left = WINDOW_SECONDS;
            wasPhased = phased;
            if (left > 0f) {
                // amount is the ship's own frame time, which runs faster while its time flow is raised
                // (Sierra's Concord, the tail of the phase-out): count the window in combat time.
                float timeMult = ship.getMutableStats().getTimeMult().getModifiedValue();
                left -= timeMult > 0f ? amount / timeMult : amount;
                if (left > 0f && ship.isAlive()) {
                    set(true);
                    status();
                    return;
                }
                left = 0f;
            }
            set(false);
        }

        void set(boolean on) {
            if (on == applied) return;
            applied = on;
            MutableShipStatsAPI s = ship.getMutableStats();
            if (on) {
                s.getBallisticWeaponDamageMult().modifyPercent(key, bonusPercent);
                s.getEnergyWeaponDamageMult().modifyPercent(key, bonusPercent);
                s.getMissileWeaponDamageMult().modifyPercent(key, bonusPercent);
            } else {
                s.getBallisticWeaponDamageMult().unmodify(key);
                s.getEnergyWeaponDamageMult().unmodify(key);
                s.getMissileWeaponDamageMult().unmodify(key);
            }
        }

        void status() {
            CombatEngineAPI engine = Global.getCombatEngine();
            if (engine == null || engine.getPlayerShip() != ship) return;
            ShipSystemAPI sys = ConcordShift.of(ship);
            String icon = sys == null ? null : sys.getSpecAPI().getIconSpriteName();
            engine.maintainStatusForPlayerShip(key, icon, ConcordShift.text("EmergenceStrikeTitle"),
                    "+" + Math.round(bonusPercent) + "% " + ConcordShift.text("EmergenceStrikeStatus"), false);
        }
    }
}
