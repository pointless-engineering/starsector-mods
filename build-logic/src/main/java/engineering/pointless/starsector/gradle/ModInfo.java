package engineering.pointless.starsector.gradle;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Reads the fields of a mod's {@code mod_info.json} that the build uses. */
final class ModInfo {
    final Map<String, Object> json;

    private ModInfo(Map<String, Object> json) {
        this.json = json;
    }

    static ModInfo read(Path file) throws IOException, LenientJson.ParseException {
        return parse(Files.readString(file, StandardCharsets.UTF_8));
    }

    @SuppressWarnings("unchecked")
    static ModInfo parse(String text) throws LenientJson.ParseException {
        Object root = LenientJson.parse(text);
        if (!(root instanceof Map)) {
            throw new LenientJson.ParseException("mod_info.json is not a JSON object");
        }
        return new ModInfo((Map<String, Object>) root);
    }

    String string(String key) {
        Object v = json.get(key);
        return v instanceof String s ? s : null;
    }

    String id() {
        return string("id");
    }

    /** The jar paths listed under {@code jars}, or an empty list. */
    List<String> jars() {
        List<String> out = new ArrayList<>();
        if (json.get("jars") instanceof List<?> list) {
            for (Object o : list) {
                if (o instanceof String s) {
                    out.add(s);
                }
            }
        }
        return out;
    }

    /**
     * The version as text: the string itself, or {@code major.minor.patch} when
     * the version is an object. Returns null if it is missing or malformed.
     */
    String version() {
        return versionText(json.get("version"));
    }

    /** Formats a version that is either a string or a major/minor/patch object. */
    static String versionText(Object v) {
        if (v instanceof String s) {
            return s;
        }
        if (v instanceof Map<?, ?> m) {
            Object major = m.get("major");
            Object minor = m.get("minor");
            Object patch = m.get("patch");
            if (major == null || minor == null) {
                return null;
            }
            String text = part(major) + "." + part(minor);
            return patch == null ? text : text + "." + part(patch);
        }
        return null;
    }

    private static String part(Object o) {
        return o instanceof BigDecimal d ? d.toPlainString() : String.valueOf(o);
    }
}
