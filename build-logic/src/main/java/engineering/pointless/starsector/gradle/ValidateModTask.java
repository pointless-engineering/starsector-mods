package engineering.pointless.starsector.gradle;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.ConfigurableFileCollection;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.InputFiles;
import org.gradle.api.tasks.Internal;
import org.gradle.api.tasks.OutputFile;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;

/**
 * Checks a mod folder without needing the game: every JSON file parses as the
 * game's relaxed JSON, every CSV row has as many fields as the header,
 * mod_info.json has its required fields and names the jar the build writes,
 * the modPlugin class has a source file, and a Version Checker .version file
 * (if any) agrees with mod_info.json, points at its published URL and is
 * listed in data/config/version/version_files.csv. IDs we own in namespaces shared by every installed mod
 * must carry {@link #ID_PREFIX}: the mod ID, the "id" column of CSV files
 * under data/campaign/, and the Ship Mastery System's mastery IDs and preset
 * names.
 */
public abstract class ValidateModTask extends DefaultTask {
    /** Fields every published mod's mod_info.json must set. */
    static final List<String> REQUIRED_FIELDS =
            List.of("id", "name", "author", "version", "description", "gameVersion");

    /**
     * Prefix for IDs in namespaces the game merges across all mods, so that
     * ours can't collide with another mod's.
     */
    static final String ID_PREFIX = "pleng_";

    /**
     * CSV files under this folder define items, rules and the like whose "id"
     * column is one namespace across all mods, so every row must be prefixed.
     */
    static final String CAMPAIGN_CSV_DIR = "data/campaign/";

    /**
     * Ship Mastery System (SMS) mastery definitions. Their "id" column names
     * masteries, which SMS merges across all mods and stores in saves.
     */
    static final String SMS_MASTERY_LIST = "data/shipmastery/mastery_list.csv";

    /**
     * SMS mastery presets. The top-level keys are preset names, which SMS
     * merges across all mods and which hull assignments refer to. The other
     * SMS files, mastery_assignments.json and mastery_aliases.json, are keyed
     * by other mods' hull IDs by design, so they aren't checked.
     */
    static final String SMS_MASTERY_PRESETS = "data/shipmastery/mastery_presets.json";

    /** The list of Version Checker files that Version Checker reads, relative to the mod folder. */
    static final String VERSION_FILES_CSV = "data/config/version/version_files.csv";

    /** Extensions of files the game reads as JSON. */
    static final Set<String> JSON_EXTENSIONS =
            Set.of("json", "version", "faction", "ship", "skin", "variant", "wpn", "proj");

    /** The mod folder. Its files are tracked through {@link #getModFiles()}. */
    @Internal
    public abstract DirectoryProperty getModDir();

    /** The mod's files, without build output. */
    @InputFiles
    @PathSensitive(PathSensitivity.RELATIVE)
    public abstract ConfigurableFileCollection getModFiles();

    /** The jar the build writes, relative to the mod folder, e.g. {@code jars/MyMod.jar}. */
    @Input
    public abstract Property<String> getJarPath();

    /** The Java source folder, relative to the mod folder. */
    @Input
    public abstract Property<String> getSourceDir();

    /**
     * Where this mod's Version Checker files are published, ending in a slash.
     * Each file's masterVersionFile must be this followed by the file name.
     */
    @Input
    public abstract Property<String> getMasterVersionFileBase();

    @OutputFile
    public abstract RegularFileProperty getReport();

    @TaskAction
    public void validate() throws IOException {
        Path dir = getModDir().get().getAsFile().toPath();
        List<String> problems = new ArrayList<>();
        int jsonCount = 0;
        int csvCount = 0;
        for (File f : getModFiles().getFiles()) {
            Path file = f.toPath();
            String rel = dir.relativize(file).toString();
            String relPath = rel.replace(File.separatorChar, '/');
            String ext = extension(file);
            if (JSON_EXTENSIONS.contains(ext)) {
                jsonCount++;
                Object root;
                try {
                    root = LenientJson.parse(Files.readString(file, StandardCharsets.UTF_8));
                } catch (LenientJson.ParseException e) {
                    problems.add(rel + ": invalid JSON: " + e.getMessage());
                    continue;
                }
                if (relPath.equals(SMS_MASTERY_PRESETS)) {
                    checkPresetNames(rel, root, problems);
                }
            } else if (ext.equals("csv")) {
                csvCount++;
                boolean checkIds = relPath.startsWith(CAMPAIGN_CSV_DIR) || relPath.equals(SMS_MASTERY_LIST);
                checkCsv(rel, Files.readString(file, StandardCharsets.UTF_8), checkIds, problems);
            }
        }
        checkModInfo(dir, problems);
        if (!problems.isEmpty()) {
            throw new GradleException("validate found problems in " + dir.getFileName() + ":\n  "
                    + String.join("\n  ", problems));
        }
        File report = getReport().get().getAsFile();
        Files.createDirectories(report.getParentFile().toPath());
        Files.writeString(report.toPath(), "OK: " + jsonCount + " JSON files, " + csvCount
                + " CSV files, mod_info.json checked, IDs prefixed with " + ID_PREFIX + ".\n");
    }

    private static String extension(Path file) {
        String name = file.getFileName().toString();
        int dot = name.lastIndexOf('.');
        return dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private static void checkCsv(String rel, String text, boolean checkIds, List<String> problems) {
        List<Csv.Row> rows;
        try {
            rows = Csv.rows(text);
        } catch (IllegalArgumentException e) {
            problems.add(rel + ": " + e.getMessage());
            return;
        }
        if (rows.isEmpty()) {
            return;
        }
        int header = rows.get(0).fields();
        for (Csv.Row row : rows) {
            if (row.fields() != header) {
                problems.add(rel + ": line " + row.line() + " has " + row.fields()
                        + " fields, but the header has " + header);
            }
        }
        int idColumn = rows.get(0).values().stream().map(String::trim).toList().indexOf("id");
        if (!checkIds || idColumn < 0) {
            return;
        }
        // The game skips rows with an empty id; a leading # marks a comment row.
        for (Csv.Row row : rows.subList(1, rows.size())) {
            if (idColumn >= row.fields()) {
                continue; // already reported as a short row
            }
            String id = row.values().get(idColumn).trim();
            if (!id.isEmpty() && !id.startsWith("#") && !row.values().get(0).trim().startsWith("#")
                    && !id.startsWith(ID_PREFIX)) {
                problems.add(rel + ": line " + row.line() + ": id \"" + id + "\" doesn't start with "
                        + ID_PREFIX);
            }
        }
    }

    private static void checkPresetNames(String rel, Object root, List<String> problems) {
        if (!(root instanceof Map<?, ?> m)) {
            problems.add(rel + ": isn't a JSON object");
            return;
        }
        for (Object key : m.keySet()) {
            if (!String.valueOf(key).startsWith(ID_PREFIX)) {
                problems.add(rel + ": preset \"" + key + "\" doesn't start with " + ID_PREFIX);
            }
        }
    }

    private void checkModInfo(Path dir, List<String> problems) throws IOException {
        Path file = dir.resolve("mod_info.json");
        if (!Files.isRegularFile(file)) {
            problems.add("mod_info.json is missing");
            return;
        }
        ModInfo info;
        try {
            info = ModInfo.read(file);
        } catch (LenientJson.ParseException e) {
            return; // already reported with the other JSON files
        }
        for (String field : REQUIRED_FIELDS) {
            Object v = info.json.get(field);
            boolean ok = field.equals("version")
                    ? info.version() != null && !info.version().isBlank()
                    : v instanceof String s && !s.isBlank();
            if (!ok) {
                problems.add("mod_info.json: \"" + field + "\" is missing or empty");
            }
        }
        if (info.json.get("id") instanceof String id && !id.isBlank() && !id.startsWith(ID_PREFIX)) {
            problems.add("mod_info.json: id \"" + id + "\" doesn't start with " + ID_PREFIX);
        }

        // The jar list must name exactly the jar the build writes. Whether the
        // jar exists can't be checked here, because validate doesn't build.
        Path srcDir = dir.resolve(getSourceDir().get());
        boolean hasSources;
        try (Stream<Path> s = Files.isDirectory(srcDir) ? Files.walk(srcDir) : Stream.empty()) {
            hasSources = s.anyMatch(p -> p.toString().endsWith(".java"));
        }
        List<String> jars = info.jars();
        String expected = getJarPath().get();
        if (hasSources && !jars.equals(List.of(expected))) {
            problems.add("mod_info.json: \"jars\" is " + jars + ", but the build writes [" + expected + "]");
        } else if (!hasSources && !jars.isEmpty()) {
            problems.add("mod_info.json: \"jars\" is " + jars + ", but the mod has no sources to build a jar from");
        }

        Object plugin = info.json.get("modPlugin");
        if (plugin != null) {
            if (!(plugin instanceof String cls) || cls.isBlank()) {
                problems.add("mod_info.json: \"modPlugin\" isn't a class name");
            } else {
                String outer = cls.contains("$") ? cls.substring(0, cls.indexOf('$')) : cls;
                Path source = srcDir.resolve(outer.replace('.', '/') + ".java");
                if (!Files.isRegularFile(source)) {
                    problems.add("mod_info.json: modPlugin " + cls + " has no source file "
                            + dir.relativize(source));
                }
            }
        }

        checkVersionFiles(dir, info, problems);
    }

    /**
     * Checks Version Checker files, which sit at the top of the mod folder.
     * Version Checker compares the installed file's modVersion with the copy
     * at masterVersionFile, so a stale version or a wrong URL breaks update
     * notices silently. It only finds the files listed in
     * {@link #VERSION_FILES_CSV}, so an unlisted file is never read.
     */
    private void checkVersionFiles(Path dir, ModInfo info, List<String> problems) throws IOException {
        List<Path> versionFiles;
        try (Stream<Path> s = Files.list(dir)) {
            versionFiles = s.filter(p -> p.toString().endsWith(".version")).sorted().toList();
        }
        Path csv = dir.resolve(VERSION_FILES_CSV);
        if (versionFiles.isEmpty() && !Files.exists(csv)) {
            return;
        }

        String version = info.version();
        String name = info.string("name");
        for (Path vf : versionFiles) {
            String rel = dir.relativize(vf).toString();
            Object root;
            try {
                root = LenientJson.parse(Files.readString(vf, StandardCharsets.UTF_8));
            } catch (LenientJson.ParseException e) {
                continue; // already reported
            }
            if (!(root instanceof Map<?, ?> m)) {
                problems.add(rel + ": isn't a JSON object");
                continue;
            }
            String vcVersion = ModInfo.versionText(m.get("modVersion"));
            if (vcVersion == null) {
                problems.add(rel + ": \"modVersion\" is missing or malformed");
            } else if (!vcVersion.equals(version)) {
                problems.add(rel + ": modVersion " + vcVersion + " doesn't match mod_info.json version "
                        + version);
            }
            Object vcName = m.get("modName");
            if (vcName == null) {
                problems.add(rel + ": \"modName\" is missing");
            } else if (!vcName.equals(name)) {
                problems.add(rel + ": modName " + quoted(vcName) + " doesn't match mod_info.json name "
                        + quoted(name));
            }
            String expectedUrl = getMasterVersionFileBase().get() + vf.getFileName();
            Object url = m.get("masterVersionFile");
            if (!expectedUrl.equals(url)) {
                problems.add(rel + ": masterVersionFile is " + quoted(url) + ", expected \"" + expectedUrl + "\"");
            }
        }

        if (!Files.isRegularFile(csv)) {
            problems.add(VERSION_FILES_CSV + " is missing, so Version Checker won't find "
                    + versionFiles.stream().map(p -> p.getFileName().toString()).toList());
            return;
        }
        List<Csv.Row> rows;
        try {
            rows = Csv.rows(Files.readString(csv, StandardCharsets.UTF_8));
        } catch (IllegalArgumentException e) {
            return; // already reported with the other CSV files
        }
        if (rows.isEmpty() || !rows.get(0).values().get(0).trim().equals("version file")) {
            problems.add(VERSION_FILES_CSV + ": the header must be \"version file\"");
            return;
        }
        List<String> listed = rows.subList(1, rows.size()).stream()
                .map(r -> r.values().get(0).trim())
                .filter(v -> !v.isEmpty() && !v.startsWith("#"))
                .toList();
        for (Path vf : versionFiles) {
            String fileName = vf.getFileName().toString();
            if (!listed.contains(fileName)) {
                problems.add(VERSION_FILES_CSV + " doesn't list " + fileName);
            }
        }
        for (String entry : listed) {
            if (!Files.isRegularFile(dir.resolve(entry))) {
                problems.add(VERSION_FILES_CSV + " lists " + entry + ", which doesn't exist");
            }
        }
    }

    private static String quoted(Object o) {
        return o instanceof String s ? "\"" + s + "\"" : String.valueOf(o);
    }
}
