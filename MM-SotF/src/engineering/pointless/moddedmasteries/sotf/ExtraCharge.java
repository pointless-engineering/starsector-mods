package engineering.pointless.moddedmasteries.sotf;

import com.fs.starfarer.api.combat.MutableShipStatsAPI;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.combat.ShipHullSpecAPI;
import com.fs.starfarer.api.combat.ShipVariantAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.util.Misc;
import shipmastery.mastery.BaseMasteryEffect;
import shipmastery.mastery.MasteryDescription;

/**
 * Extra Charge: Concord Shift holds more charges (the strength, rounded, at least 1). Added to the
 * system-uses stat before the ship is built, which is when the engine sizes the system's charges
 * and fills them, so the ship starts with them ready. Only on hulls whose system (or defense
 * system) is Concord Shift. Curated only: no random selection.
 */
public class ExtraCharge extends BaseMasteryEffect {

    int charges(float strength) {
        return Math.max(1, Math.round(strength));
    }

    @Override
    public MasteryDescription getDescription(ShipVariantAPI selectedVariant, FleetMemberAPI selectedFleetMember) {
        return MasteryDescription.init(ConcordShift.text("ExtraCharge"))
                .params("+" + charges(getStrength(selectedVariant)))
                .colors(Misc.getHighlightColor());
    }

    @Override
    public void addPostDescriptionSection(TooltipMakerAPI tooltip, ShipVariantAPI selectedVariant,
                                          FleetMemberAPI selectedFleetMember) {
        tooltip.addPara(ConcordShift.text("ExtraChargePost"), 0f);
    }

    @Override
    public void applyEffectsBeforeShipCreation(ShipAPI.HullSize hullSize, MutableShipStatsAPI stats) {
        if (!ConcordShift.on(stats)) return;
        stats.getSystemUsesBonus().modifyFlat(id, charges(getStrength(stats)));
    }

    @Override
    public Float getSelectionWeight(ShipHullSpecAPI spec) {
        return null;
    }

    @Override
    public float getNPCWeight(FleetMemberAPI fm) {
        return 0.25f;
    }
}
