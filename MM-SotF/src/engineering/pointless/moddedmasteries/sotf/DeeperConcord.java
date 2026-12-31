package engineering.pointless.moddedmasteries.sotf;

import com.fs.starfarer.api.combat.MutableShipStatsAPI;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.combat.ShipHullSpecAPI;
import com.fs.starfarer.api.combat.ShipVariantAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.impl.campaign.ids.Stats;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.util.Misc;
import shipmastery.mastery.BaseMasteryEffect;
import shipmastery.mastery.MasteryDescription;

/**
 * Deeper Concord: Concord Shift's time-flow bonus while phased grows by the strength (a fraction).
 * Concord Shift's time multiplier is {@code 1 + 2 x} the vanilla phase time-bonus stat
 * ({@link Stats#PHASE_TIME_BONUS_MULT}), so scaling that stat scales the part above 1x. Only on
 * hulls whose system (or defense system) is Concord Shift. Curated only: no random selection.
 */
public class DeeperConcord extends BaseMasteryEffect {
    /** Concord Shift's own time multiplier at a bonus stat of 1. */
    static final float BASE_TIME_MULT = 3f;

    @Override
    public MasteryDescription getDescription(ShipVariantAPI selectedVariant, FleetMemberAPI selectedFleetMember) {
        return MasteryDescription.init(ConcordShift.text("DeeperConcord"))
                .params(ConcordShift.percent(getStrength(selectedVariant)))
                .colors(Misc.getHighlightColor());
    }

    @Override
    public void addPostDescriptionSection(TooltipMakerAPI tooltip, ShipVariantAPI selectedVariant,
                                          FleetMemberAPI selectedFleetMember) {
        float s = getStrength(selectedVariant);
        tooltip.addPara(ConcordShift.text("DeeperConcordPost"), 0f, Misc.getHighlightColor(),
                Misc.getRoundedValueMaxOneAfterDecimal(1f + (BASE_TIME_MULT - 1f) * (1f + s)) + "x",
                Misc.getRoundedValueMaxOneAfterDecimal(BASE_TIME_MULT) + "x");
    }

    @Override
    public void applyEffectsBeforeShipCreation(ShipAPI.HullSize hullSize, MutableShipStatsAPI stats) {
        if (!ConcordShift.on(stats)) return;
        stats.getDynamic().getStat(Stats.PHASE_TIME_BONUS_MULT).modifyMult(id, 1f + getStrength(stats));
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
