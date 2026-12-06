package engineering.pointless.starsector.gradle;

import java.io.IOException;
import java.io.StringReader;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.TreeMap;
import org.gradle.api.GradleException;

/**
 * Finds the local Starsector install, the game jars the mods compile against,
 * and other installed mods by their mod ID.
 */
final class StarsectorInstall {
    static final String PROPERTY = "starsector.dir";
    static final String ENV = "STARSECTOR_DIR";

    /**
     * The game's jars every mod compiles against. Names ending in {@code *}
     * match every jar with that prefix.
     */
    static final List<String> GAME_JARS = List.of(
            "starfarer.api.jar", "json.jar", "lwjgl*", "log4j-1.2.9.jar", "xstream-1.4.10.jar");

    final Path gameDir;
    /** The folder holding the game's jars: the game folder, or starsector-core on Windows. */
    final Path coreDir;

    private StarsectorInstall(Path gameDir, Path coreDir) {
        this.gameDir = gameDir;
        this.coreDir = coreDir;
    }

    /**
     * Locates the game from {@code starsector.dir} in local.properties, or else
     * the STARSECTOR_DIR environment variable. There is deliberately no default
     * path: a wrong guess would compile against the wrong game version.
     *
     * @param rootDir the repository root, which holds local.properties and
     *     against which a relative path is resolved
     * @param localProperties the text of local.properties, or null if absent
     * @param env the value of STARSECTOR_DIR, or null if unset
     */
    static StarsectorInstall locate(Path rootDir, String localProperties, String env) {
        String dir = null;
        String source = null;
        if (localProperties != null) {
            Properties p = new Properties();
            try {
                p.load(new StringReader(localProperties));
            } catch (IOException e) {
                throw new GradleException("Couldn't read local.properties: " + e.getMessage(), e);
            }
            dir = blankToNull(p.getProperty(PROPERTY));
            source = rootDir.resolve("local.properties") + " (" + PROPERTY + ")";
        }
        if (dir == null) {
            dir = blankToNull(env);
            source = "the " + ENV + " environment variable";
        }
        if (dir == null) {
            throw new GradleException("The Starsector game folder isn't configured, and compiling needs its jars."
                    + " Set " + PROPERTY + " in " + rootDir.resolve("local.properties")
                    + " (for example \"" + PROPERTY + "=/path/to/starsector\"; on Windows use forward slashes),"
                    + " or set the " + ENV + " environment variable."
                    + " The validate task doesn't need it.");
        }
        Path gameDir = rootDir.resolve(dir).normalize();
        Path coreDir = gameDir;
        if (!Files.isRegularFile(coreDir.resolve("starfarer.api.jar"))) {
            coreDir = gameDir.resolve("starsector-core");
        }
        if (!Files.isRegularFile(coreDir.resolve("starfarer.api.jar"))) {
            throw new GradleException("The Starsector game folder " + gameDir + " (from " + source
                    + ") doesn't contain starfarer.api.jar, either directly or in starsector-core/.");
        }
        return new StarsectorInstall(gameDir, coreDir);
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    /** The game jars named in {@link #GAME_JARS}. */
    List<Path> gameJars() {
        List<Path> out = new ArrayList<>();
        for (String name : GAME_JARS) {
            if (name.endsWith("*")) {
                String prefix = name.substring(0, name.length() - 1);
                List<Path> matches = new ArrayList<>();
                try (DirectoryStream<Path> ds = Files.newDirectoryStream(coreDir, prefix + "*.jar")) {
                    ds.forEach(matches::add);
                } catch (IOException e) {
                    throw new GradleException("Couldn't list " + coreDir + ": " + e.getMessage(), e);
                }
                if (matches.isEmpty()) {
                    throw new GradleException("No " + prefix + "*.jar in " + coreDir);
                }
                matches.sort(null);
                out.addAll(matches);
            } else {
                Path jar = coreDir.resolve(name);
                if (!Files.isRegularFile(jar)) {
                    throw new GradleException("Missing game jar " + jar);
                }
                out.add(jar);
            }
        }
        return out;
    }

    /**
     * Returns the jars of the installed mods with the given IDs, as listed in
     * each mod's mod_info.json. Mods are found by reading
     * {@code <game>/mods/*}{@code /mod_info.json} (following symlinks), not by
     * folder name, because folder names usually carry a version.
     */
    List<Path> modJars(Collection<String> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        Map<String, List<Path>> foldersById = new TreeMap<>();
        Map<Path, ModInfo> infos = new LinkedHashMap<>();
        List<String> unreadable = new ArrayList<>();
        Path modsDir = gameDir.resolve("mods");
        List<Path> folders = new ArrayList<>();
        try (DirectoryStream<Path> ds = Files.newDirectoryStream(modsDir)) {
            ds.forEach(folders::add);
        } catch (IOException e) {
            throw new GradleException("Couldn't list " + modsDir + ": " + e.getMessage(), e);
        }
        folders.sort(null);
        for (Path folder : folders) {
            Path file = folder.resolve("mod_info.json");
            if (!Files.isRegularFile(file)) {
                continue;
            }
            try {
                ModInfo info = ModInfo.read(file);
                if (info.id() != null) {
                    foldersById.computeIfAbsent(info.id(), k -> new ArrayList<>()).add(folder);
                    infos.put(folder, info);
                }
            } catch (IOException | LenientJson.ParseException e) {
                unreadable.add(file + ": " + e.getMessage());
            }
        }
        List<Path> out = new ArrayList<>();
        for (String id : ids) {
            List<Path> found = foldersById.getOrDefault(id, List.of());
            if (found.isEmpty()) {
                String hint = unreadable.isEmpty() ? "" : " These mod_info.json files couldn't be read: " + unreadable;
                throw new GradleException("No mod with id \"" + id + "\" is installed in " + modsDir + "." + hint);
            }
            if (found.size() > 1) {
                // The game can't load two mods with one ID either, so don't guess.
                throw new GradleException("More than one mod in " + modsDir + " has id \"" + id + "\": " + found
                        + ". Disable the extra ones (for example by renaming their mod_info.json).");
            }
            Path folder = found.get(0);
            List<String> jars = infos.get(folder).jars();
            if (jars.isEmpty()) {
                throw new GradleException("Mod \"" + id + "\" (" + folder + ") lists no jars in mod_info.json.");
            }
            for (String jar : jars) {
                Path p = folder.resolve(jar);
                if (!Files.isRegularFile(p)) {
                    throw new GradleException("Mod \"" + id + "\" lists " + jar + ", but " + p + " doesn't exist.");
                }
                out.add(p);
            }
        }
        return out;
    }
}
