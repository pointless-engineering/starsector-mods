package engineering.pointless.defaultcharacternames;

import lunalib.lunaSettings.LunaSettings;

/** The only class that references LunaLib; load it only when LunaLib is enabled (see Settings). */
final class LunaReader {

    private LunaReader() {}

    static String getString(String fieldId) {
        return LunaSettings.getString(Settings.MOD_ID, fieldId);
    }

    static Boolean getBoolean(String fieldId) {
        return LunaSettings.getBoolean(Settings.MOD_ID, fieldId);
    }
}
