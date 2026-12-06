package engineering.pointless.defaultcharacternames;

import com.fs.starfarer.api.BaseModPlugin;

/** Installs the faction-setup defaults (the new-game name is a dialog plugin; see settings.json). */
public class DefaultCharacterNamesModPlugin extends BaseModPlugin {

    @Override
    public void onGameLoad(boolean newGame) {
        FactionDefaultsScript.install();
    }
}
