package engineering.pointless.defaultcharacternames;

import com.fs.starfarer.api.EveryFrameScript;
import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.BaseCampaignEventListener;
import com.fs.starfarer.api.campaign.CampaignUIAPI;
import com.fs.starfarer.api.campaign.InteractionDialogAPI;
import com.fs.starfarer.api.campaign.SectorEntityToken;
import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.util.Misc;

/**
 * Decides when the faction defaults are in place (see FactionDefaults). Transient: re-added on
 * every load, so nothing of this mod's classes goes into the save.
 *
 * - Set when an interaction dialog opens on an uncolonized planet (condition-only market), where
 *   the first colony is founded and the vanilla setup dialog opens. Narrowed to those so that
 *   ships recovered in salvage dialogs before setup keep the game's prefix.
 * - Set while the player faction owns a market but is not set up (Nexerelin's setup nag: own
 *   faction starts, captured markets).
 * - Undone once no dialog is open, no market is owned, and setup has not happened.
 */
final class FactionDefaultsScript extends BaseCampaignEventListener implements EveryFrameScript {

    private boolean done;
    /** apply() already ran for the "owns a market" case since the last undo. */
    private boolean appliedForMarkets;

    FactionDefaultsScript() {
        super(false); // registered as a transient listener by the mod plugin
    }

    static void install() {
        if (Misc.isPlayerFactionSetUp()) {
            FactionDefaults.forget();
            return;
        }
        FactionDefaultsScript s = new FactionDefaultsScript();
        Global.getSector().addTransientListener(s);
        Global.getSector().addTransientScript(s);
        // Before any frame, so Nexerelin's nag (an own-faction start) finds the defaults set.
        if (ownsMarket()) {
            FactionDefaults.apply();
            s.appliedForMarkets = true;
        }
    }

    @Override
    public void reportShownInteractionDialog(InteractionDialogAPI dialog) {
        if (done || dialog == null || Misc.isPlayerFactionSetUp()) return;
        SectorEntityToken target = dialog.getInteractionTarget();
        if (target == null) return;
        MarketAPI market = target.getMarket();
        if (market != null && market.isPlanetConditionMarketOnly()) {
            safely(true);
        }
    }

    @Override
    public void advance(float amount) {
        if (done) return;
        if (Misc.isPlayerFactionSetUp()) {
            FactionDefaults.forget(); // the values are now the player's
            done = true; // isDone() makes the engine drop the script
            Global.getSector().removeListener(this);
            return;
        }
        if (ownsMarket()) {
            if (!appliedForMarkets) {
                safely(true);
                appliedForMarkets = true;
            }
            return;
        }
        appliedForMarkets = false;
        if (!FactionDefaults.hasRecord()) return;
        CampaignUIAPI ui = Global.getSector().getCampaignUI();
        if (ui.getCurrentInteractionDialog() != null || ui.isShowingDialog()) return;
        safely(false);
    }

    private static boolean ownsMarket() {
        return !Misc.getPlayerMarkets(false).isEmpty();
    }

    /** Never let a convenience feature break the campaign. */
    private void safely(boolean apply) {
        try {
            if (apply) FactionDefaults.apply();
            else FactionDefaults.revert();
        } catch (RuntimeException e) {
            Settings.LOG.warn("Default Character and Faction Names: faction defaults disabled for this session", e);
            done = true;
        }
    }

    @Override
    public boolean isDone() {
        return done;
    }

    @Override
    public boolean runWhilePaused() {
        return true;
    }
}
