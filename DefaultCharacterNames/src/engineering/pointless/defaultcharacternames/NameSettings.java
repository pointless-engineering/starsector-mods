package engineering.pointless.defaultcharacternames;

import java.util.HashMap;
import java.util.Map;

import com.fs.starfarer.api.util.Misc;

/** Default character name per honorific: LunaLib settings if present, else built-in values. */
final class NameSettings {

    static final String DEFAULT_SIR = "John Starsector";
    static final String DEFAULT_MAAM = "Jane Starsector";
    static final String DEFAULT_CAPTAIN = "Jean Starsector";

    private NameSettings() {}

    /** Honorific to default name. A blank value means "no default for this honorific". */
    static Map<String, String> load() {
        Map<String, String> names = new HashMap<>();
        put(names, Misc.SIR, "dcn_sir", DEFAULT_SIR);
        put(names, Misc.MAAM, "dcn_maam", DEFAULT_MAAM);
        put(names, Misc.CAPTAIN, "dcn_captain", DEFAULT_CAPTAIN);
        return names;
    }

    private static void put(Map<String, String> names, String honorific, String fieldId, String builtIn) {
        String v = Settings.getString(fieldId);
        names.put(honorific, v != null ? v.trim() : builtIn);
    }
}
