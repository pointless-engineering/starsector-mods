package engineering.pointless.defaultcharacternames;

import java.util.HashMap;
import java.util.Map;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.FactionAPI;
import com.fs.starfarer.api.util.Misc;

/**
 * Configurable defaults for the player-faction setup dialog.
 *
 * The engine dialog takes its initial values from the player faction's overrides (display name,
 * with-article name, is/are, a/an, ship prefix) and falls back to its own picks where they are
 * null. Those overrides are also live before setup (the spec name is "Your", the prefix "ISS"),
 * so the defaults are set only just before the dialog can open, and undone afterwards if setup
 * did not happen.
 *
 * Rules that keep this safe:
 * - Set a field only if its override is null, so a value set by the player or another mod is
 *   never replaced.
 * - Record what was set (in sector persistent data, plain vanilla types). Undo a field only if it
 *   still holds the recorded value.
 * - Once the faction is set up (Misc.isPlayerFactionSetUp), drop the record and never touch the
 *   faction again.
 */
final class FactionDefaults {

    private static final String RECORD_KEY = "pleng_default_character_names_factionDefaultsSet";

    private static final String F_NAME = "name";
    private static final String F_WITH_ARTICLE = "withArticle";
    private static final String F_IS_ARE = "isAre";
    private static final String F_A_AN = "aAn";
    private static final String F_PREFIX = "prefix";

    static final String GAME_DEFAULT = "Game Default";

    private FactionDefaults() {}

    /** Sets the configured defaults on fields that are still null. No-op once set up. */
    static void apply() {
        if (Misc.isPlayerFactionSetUp()) {
            forget();
            return;
        }
        FactionAPI f = Global.getSector().getPlayerFaction();
        Map<String, String> rec = record(true);

        String name = configuredName();
        if (name != null && f.getDisplayNameOverride() == null) {
            f.setDisplayNameOverride(name);
            rec.put(F_NAME, name);
        }

        // "the": the dialog only checks whether this override starts with "the". When a name is
        // set, also set this override to match it, so text shown before setup stays consistent.
        String the = Settings.getString("dcn_the");
        boolean theSet = the != null && !GAME_DEFAULT.equals(the);
        if ((theSet || rec.containsKey(F_NAME)) && f.getDisplayNameWithArticleOverride() == null) {
            String base = f.getDisplayName();
            String v = theSet && the.startsWith("Use") ? "the " + base : base;
            f.setDisplayNameWithArticleOverride(v);
            rec.put(F_WITH_ARTICLE, v);
        }

        String isAre = radioWord("dcn_isAre"); // "Use 'is'" -> "is"
        if (isAre != null && f.getDisplayIsOrAreOverride() == null) {
            f.setDisplayIsOrAreOverride(isAre);
            rec.put(F_IS_ARE, isAre);
        }

        String aAn = radioWord("dcn_aAn"); // "Use 'an'" -> "an"
        if (aAn != null && f.getPersonNamePrefixAOrAnOverride() == null) {
            f.setPersonNamePrefixAOrAnOverride(aAn);
            rec.put(F_A_AN, aAn);
        }

        if (Boolean.TRUE.equals(Settings.getBoolean("dcn_prefixEnabled"))
                && f.getShipNamePrefixOverride() == null) {
            String p = Settings.getString("dcn_prefix");
            p = p == null ? "" : p.trim(); // empty is a valid choice: no prefix
            f.setShipNamePrefixOverride(p);
            rec.put(F_PREFIX, p);
        }

        if (rec.isEmpty()) forget();
    }

    /** Undoes what apply() set, unless the faction was set up meanwhile. */
    static void revert() {
        Map<String, String> rec = record(false);
        if (rec == null) return;
        if (!Misc.isPlayerFactionSetUp()) {
            FactionAPI f = Global.getSector().getPlayerFaction();
            if (rec.containsKey(F_NAME) && rec.get(F_NAME).equals(f.getDisplayNameOverride()))
                f.setDisplayNameOverride(null);
            if (rec.containsKey(F_WITH_ARTICLE) && rec.get(F_WITH_ARTICLE).equals(f.getDisplayNameWithArticleOverride()))
                f.setDisplayNameWithArticleOverride(null);
            if (rec.containsKey(F_IS_ARE) && rec.get(F_IS_ARE).equals(f.getDisplayIsOrAreOverride()))
                f.setDisplayIsOrAreOverride(null);
            if (rec.containsKey(F_A_AN) && rec.get(F_A_AN).equals(f.getPersonNamePrefixAOrAnOverride()))
                f.setPersonNamePrefixAOrAnOverride(null);
            if (rec.containsKey(F_PREFIX) && rec.get(F_PREFIX).equals(f.getShipNamePrefixOverride()))
                f.setShipNamePrefixOverride(null);
        }
        forget();
    }

    static boolean hasRecord() {
        return record(false) != null;
    }

    /** Drops the record without touching the faction (setup happened: the values are the player's). */
    static void forget() {
        Global.getSector().getPersistentData().remove(RECORD_KEY);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, String> record(boolean create) {
        Map<String, Object> pd = Global.getSector().getPersistentData();
        Object o = pd.get(RECORD_KEY);
        if (o instanceof Map) return (Map<String, String>) o;
        if (!create) return null;
        Map<String, String> m = new HashMap<>();
        pd.put(RECORD_KEY, m);
        return m;
    }

    /** The configured faction name with {surname} filled in, or null to keep the game's pick. */
    static String configuredName() {
        if (!Boolean.TRUE.equals(Settings.getBoolean("dcn_factionNameEnabled"))) return null;
        String template = Settings.getString("dcn_factionName");
        if (template == null || template.trim().isEmpty()) return null;
        String name = template.trim();
        if (name.contains("{surname}")) {
            String surname = surname(Global.getSector().getCharacterData().getName());
            if (surname == null) return null; // no usable player name: keep the game's pick
            name = name.replace("{surname}", surname);
        }
        return name.trim().isEmpty() ? null : name.trim();
    }

    /**
     * The game's own rule (setup dialog): the last word longer than 3 characters. Unlike the
     * game, which then falls back to a generated name, use the last word.
     */
    static String surname(String playerName) {
        if (playerName == null || playerName.trim().isEmpty()) return null;
        String[] words = playerName.trim().split("\\s+");
        for (int i = words.length - 1; i >= 0; i--) {
            if (words[i].length() > 3) return words[i];
        }
        return words[words.length - 1];
    }

    /**
     * "Use 'is'" -> "is"; "Game Default" or missing -> null. Single quotes around the word are
     * removed. The older unquoted form "Use is" still gives "is", because existing LunaLib
     * settings files store it.
     */
    private static String radioWord(String fieldId) {
        String v = Settings.getString(fieldId);
        if (v == null || GAME_DEFAULT.equals(v) || !v.startsWith("Use ")) return null;
        String w = v.substring(4).trim();
        if (w.length() >= 2 && w.startsWith("'") && w.endsWith("'")) {
            w = w.substring(1, w.length() - 1).trim();
        }
        return w;
    }
}
