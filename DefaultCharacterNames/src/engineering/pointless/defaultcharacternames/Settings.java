package engineering.pointless.defaultcharacternames;

import org.apache.log4j.Logger;

import com.fs.starfarer.api.Global;

/**
 * Raw access to this mod's LunaLib settings. LunaLib is optional: without it (or if it fails),
 * every read returns null and callers use their built-in defaults.
 */
final class Settings {

    static final String MOD_ID = "pleng_default_character_names";
    static final Logger LOG = Global.getLogger(Settings.class);

    private Settings() {}

    private static boolean lunaUsable() {
        return Global.getSettings().getModManager().isModEnabled("lunalib");
    }

    /** Null if LunaLib is absent, the field is missing, or reading fails. */
    static String getString(String fieldId) {
        if (!lunaUsable()) return null;
        // LunaReader is the only class naming LunaLib types, so it is loaded only on this path.
        try {
            return LunaReader.getString(fieldId);
        } catch (Throwable t) { // incl. NoClassDefFoundError from an incompatible LunaLib
            LOG.warn("Could not read LunaLib setting " + fieldId, t);
            return null;
        }
    }

    /** Null if LunaLib is absent, the field is missing, or reading fails. */
    static Boolean getBoolean(String fieldId) {
        if (!lunaUsable()) return null;
        try {
            return LunaReader.getBoolean(fieldId);
        } catch (Throwable t) {
            LOG.warn("Could not read LunaLib setting " + fieldId, t);
            return null;
        }
    }
}
