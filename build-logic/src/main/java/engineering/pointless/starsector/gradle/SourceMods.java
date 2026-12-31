package engineering.pointless.starsector.gradle;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.gradle.api.GradleException;
import org.gradle.api.Project;
import org.gradle.api.artifacts.Dependency;
import org.gradle.api.artifacts.dsl.DependencyHandler;
import org.gradle.api.initialization.IncludedBuild;

/**
 * Finds the mods that {@code compileAgainst} IDs name among mod folders built
 * from source, so that a mod can compile against another of our mods before
 * (or without) it being installed in the game.
 *
 * <p>A source mod is either another project of the same build, or a mod
 * project of an included build (for example the private build including
 * {@code ../mods} to reach the Modded Masteries core). A source mod wins over
 * an installed copy with the same ID: after the install step, the installed
 * copy is a symlink to the same folder, and the source is what is being
 * built. IDs that no source mod has are still looked up in the game's mods
 * folder, with its duplicate-ID check.
 */
final class SourceMods {
    /**
     * Group given to every mod project. A project dependency into an included
     * build is declared by coordinates, which Gradle substitutes with the
     * included project whose group and name match; the name is the mod's
     * folder name.
     */
    static final String GROUP = "engineering.pointless.starsector-mod";

    /** One mod folder built from source. */
    record Source(Path dir, String description, Dependency dependency) {}

    /** A project of the same build or of an included build that may be a mod. */
    private record Candidate(Path dir, String description, DependencyFactory dependency) {}

    @FunctionalInterface
    private interface DependencyFactory {
        Dependency create(DependencyHandler deps);
    }

    private final List<Candidate> candidates;
    private final Path selfDir;
    private final DependencyHandler deps;
    private Map<String, List<Source>> byId;

    /**
     * Collects the candidate folders. Call this when the plugin is applied:
     * the set of projects is fixed by then, and nothing is read from disk yet.
     */
    SourceMods(Project project) {
        this.selfDir = project.getProjectDir().toPath().toAbsolutePath().normalize();
        this.deps = project.getDependencies();
        List<Candidate> out = new ArrayList<>();
        for (Project p : project.getRootProject().getAllprojects()) {
            String path = p.getPath();
            out.add(new Candidate(p.getProjectDir().toPath().toAbsolutePath().normalize(),
                    "project " + path, d -> d.project(Map.of("path", path))));
        }
        // Included builds expose no list of their projects, so this relies on
        // the layout every mod build here uses: each mod is a direct subfolder
        // of the build's root, included under its folder name, with its own
        // build.gradle.kts.
        for (IncludedBuild build : project.getGradle().getIncludedBuilds()) {
            Path root = build.getProjectDir().toPath().toAbsolutePath().normalize();
            List<Path> folders = new ArrayList<>();
            try (DirectoryStream<Path> ds = Files.newDirectoryStream(root)) {
                ds.forEach(folders::add);
            } catch (IOException e) {
                throw new GradleException("Couldn't list included build " + root + ": " + e.getMessage(), e);
            }
            folders.sort(null);
            for (Path folder : folders) {
                if (Files.isRegularFile(folder.resolve("build.gradle.kts"))) {
                    String name = folder.getFileName().toString();
                    out.add(new Candidate(folder, "project :" + name + " of included build " + root,
                            d -> d.create(GROUP + ":" + name)));
                }
            }
        }
        this.candidates = out;
    }

    /**
     * Returns the source mod with this ID, or null if there is none. Fails if
     * more than one source folder has the ID, as the game would.
     */
    Source find(String id) {
        List<Source> found = scan().getOrDefault(id, List.of());
        if (found.size() > 1) {
            throw new GradleException("More than one mod built from source has id \"" + id + "\": "
                    + found.stream().map(Source::description).toList() + ".");
        }
        return found.isEmpty() ? null : found.get(0);
    }

    /** The dependencies on the source mods among these IDs. */
    List<Dependency> dependencies(Collection<String> ids) {
        List<Dependency> out = new ArrayList<>();
        for (String id : ids) {
            Source s = find(id);
            if (s != null) {
                out.add(s.dependency());
            }
        }
        return out;
    }

    /** The IDs that no source mod has, to look up in the game's mods folder. */
    List<String> notFromSource(Collection<String> ids) {
        List<String> out = new ArrayList<>();
        for (String id : ids) {
            if (find(id) == null) {
                out.add(id);
            }
        }
        return out;
    }

    private synchronized Map<String, List<Source>> scan() {
        if (byId != null) {
            return byId;
        }
        Map<String, List<Source>> map = new LinkedHashMap<>();
        for (Candidate c : candidates) {
            if (c.dir().equals(selfDir)) {
                continue;
            }
            Path file = c.dir().resolve("mod_info.json");
            if (!Files.isRegularFile(file)) {
                continue;
            }
            String id;
            try {
                id = ModInfo.read(file).id();
            } catch (IOException | LenientJson.ParseException e) {
                throw new GradleException(file + ": " + e.getMessage(), e);
            }
            if (id != null) {
                map.computeIfAbsent(id, k -> new ArrayList<>())
                        .add(new Source(c.dir(), c.description(), c.dependency().create(deps)));
            }
        }
        byId = map;
        return map;
    }
}
