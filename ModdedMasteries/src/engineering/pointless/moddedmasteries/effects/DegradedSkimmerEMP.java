package engineering.pointless.moddedmasteries.effects;

import shipmastery.mastery.impl.combat.shipsystems.SkimmerEMP;

/**
 * SMS's SkimmerEMP for the vanilla Degraded Phase Skimmer ({@code displacer_degraded}), used by ET, IX
 * and vanilla Wolf (P) hulls. Only the system id differs (PLAN D11).
 */
public class DegradedSkimmerEMP extends SkimmerEMP {
    @Override
    public String getSystemSpecId() {
        return "displacer_degraded";
    }
}
