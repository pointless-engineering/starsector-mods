package engineering.pointless.starsector.gradle;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import org.gradle.api.GradleException;
import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.artifacts.Dependency;
import org.gradle.api.file.DuplicatesStrategy;
import org.gradle.api.file.RegularFile;
import org.gradle.api.plugins.JavaPlugin;
import org.gradle.api.plugins.JavaPluginExtension;
import org.gradle.api.provider.Provider;
import org.gradle.api.tasks.SourceSet;
import org.gradle.api.tasks.TaskProvider;
import org.gradle.api.tasks.bundling.Jar;
import org.gradle.api.tasks.bundling.Zip;
import org.gradle.api.tasks.compile.JavaCompile;
import org.gradle.language.base.plugins.LifecycleBasePlugin;

/**
 * Convention plugin for a Starsector mod folder (plugin id "starsector-mod").
 *
 * <p>The project directory is the mod folder: mod_info.json and data/ at the
 * top, Java sources in src/, and the jar written to jars/&lt;Mod&gt;.jar, where
 * &lt;Mod&gt; is the folder name. The jar is written in place, because the
 * development install loads mod folders through symlinks.
 *
 * <p>Tasks added: {@code checkNoReflection} (run by {@code check}),
 * {@code validate} (needs no game files) and {@code packageMod}.
 */
public class StarsectorModPlugin implements Plugin<Project> {
    /**
     * Raw-file URL of the public repository's main branch. Version Checker
     * fetches each mod's .version file from here, so validate checks that
     * masterVersionFile points at the file's own path under it.
     */
    static final String RAW_BASE_URL =
            "https://raw.githubusercontent.com/pointless-engineering/starsector-mods/main/";

    @Override
    public void apply(Project project) {
        project.getPluginManager().apply(JavaPlugin.class);
        StarsectorModExtension ext =
                project.getExtensions().create("starsectorMod", StarsectorModExtension.class);

        String modName = project.getName();
        String jarPath = "jars/" + modName + ".jar";
        String sourceDir = "src";
        File modDir = project.getProjectDir();
        Path rootDir = project.getRootDir().toPath();

        // Sources live directly in src/; there are no resources or tests.
        JavaPluginExtension java = project.getExtensions().getByType(JavaPluginExtension.class);
        SourceSet main = java.getSourceSets().getByName(SourceSet.MAIN_SOURCE_SET_NAME);
        main.getJava().setSrcDirs(List.of(sourceDir));
        main.getResources().setSrcDirs(List.of());
        SourceSet test = java.getSourceSets().getByName(SourceSet.TEST_SOURCE_SET_NAME);
        test.getJava().setSrcDirs(List.of());
        test.getResources().setSrcDirs(List.of());

        // Dependency mods built from source (another project of this build, or
        // a mod project of an included build) are compiled against as projects;
        // see SourceMods. The rest come from the game's mods folder below.
        project.setGroup(SourceMods.GROUP);
        SourceMods sourceMods = new SourceMods(project);
        project.getConfigurations().getByName(JavaPlugin.COMPILE_ONLY_CONFIGURATION_NAME).getDependencies()
                .addAllLater(project.getObjects().listProperty(Dependency.class)
                        .value(ext.getCompileAgainst().map(sourceMods::dependencies)));

        // The game's jars and the installed dependency mods' jars. They are looked
        // up only when compiling, so tasks such as validate work without the game.
        Provider<String> localProperties = project.getProviders()
                .fileContents(project.getRootProject().getLayout().getProjectDirectory().file("local.properties"))
                .getAsText();
        Provider<String> env = project.getProviders().environmentVariable(StarsectorInstall.ENV);
        project.getDependencies().add(JavaPlugin.COMPILE_ONLY_CONFIGURATION_NAME, project.files(
                (Callable<List<File>>) () -> {
                    StarsectorInstall install =
                            StarsectorInstall.locate(rootDir, localProperties.getOrNull(), env.getOrNull());
                    List<File> files = new ArrayList<>();
                    install.gameJars().forEach(p -> files.add(p.toFile()));
                    install.modJars(sourceMods.notFromSource(ext.getCompileAgainst().get())).forEach(p -> files.add(p.toFile()));
                    return files;
                }));

        // Same flags as the old build.sh scripts: javac --release 17 -nowarn.
        // javac's default debug info is source and line numbers; Gradle would
        // otherwise add local variable tables too.
        project.getTasks().withType(JavaCompile.class).configureEach(t -> {
            t.getOptions().getRelease().set(17);
            t.getOptions().setEncoding("UTF-8");
            t.getOptions().setWarnings(false);
            t.getOptions().getDebugOptions().setDebugLevel("source,lines");
        });

        TaskProvider<Jar> jar = project.getTasks().named(JavaPlugin.JAR_TASK_NAME, Jar.class, t -> {
            t.getDestinationDirectory().set(project.getLayout().getProjectDirectory().dir("jars"));
            t.getArchiveFileName().set(modName + ".jar");
        });

        TaskProvider<ReflectCheckTask> reflect =
                project.getTasks().register("checkNoReflection", ReflectCheckTask.class, t -> {
                    t.setGroup(LifecycleBasePlugin.VERIFICATION_GROUP);
                    t.setDescription("Fails if a compiled class references java.lang.reflect,"
                            + " which Starsector's mod classloader rejects.");
                    t.getClasses().from(main.getOutput().getClassesDirs());
                    t.getReport().set(project.getLayout().getBuildDirectory().file("reports/reflect-check.txt"));
                });

        TaskProvider<ValidateModTask> validate =
                project.getTasks().register("validate", ValidateModTask.class, t -> {
                    t.setGroup(LifecycleBasePlugin.VERIFICATION_GROUP);
                    t.setDescription("Checks the mod's JSON, CSV and mod_info.json. Needs no game files.");
                    t.getModDir().set(modDir);
                    t.getModFiles().from(project.fileTree(modDir, f -> f.exclude("build/**", "bin/**", "jars/**", ".gradle/**")));
                    t.getJarPath().set(jarPath);
                    t.getSourceDir().set(sourceDir);
                    t.getMasterVersionFileBase().set(RAW_BASE_URL
                            + rootDir.relativize(modDir.toPath()).toString().replace(File.separatorChar, '/') + "/");
                    t.getReport().set(project.getLayout().getBuildDirectory().file("reports/validate.txt"));
                });

        project.getTasks().named(LifecycleBasePlugin.CHECK_TASK_NAME, t -> t.dependsOn(reflect, validate));

        RegularFile modInfoFile = project.getLayout().getProjectDirectory().file("mod_info.json");
        Provider<String> version = project.getProviders().fileContents(modInfoFile).getAsText().map(text -> {
            try {
                String v = ModInfo.parse(text).version();
                if (v == null || v.isBlank()) {
                    throw new GradleException(modInfoFile + " has no version");
                }
                return v;
            } catch (LenientJson.ParseException e) {
                throw new GradleException(modInfoFile + ": " + e.getMessage(), e);
            }
        });
        boolean ownLicense = new File(modDir, "LICENSE").isFile();
        project.getTasks().register("packageMod", Zip.class, t -> {
            t.setGroup(LifecycleBasePlugin.BUILD_GROUP);
            t.setDescription("Builds build/dist/" + modName + "-<version>.zip at the repository root,"
                    + " for a release.");
            t.dependsOn(LifecycleBasePlugin.CHECK_TASK_NAME);
            t.getDestinationDirectory().set(project.getRootProject().getLayout().getBuildDirectory().dir("dist"));
            t.getArchiveFileName().set(version.map(v -> modName + "-" + v + ".zip"));
            t.setPreserveFileTimestamps(false);
            t.setReproducibleFileOrder(true);
            t.setDuplicatesStrategy(DuplicatesStrategy.FAIL);
            // Everything a player needs: the mod folder without its sources,
            // build files and build output, plus the freshly built jar.
            t.into(modName, spec -> {
                spec.from(modDir, c -> c.exclude(sourceDir + "/**", "build/**", "bin/**", "jars/**", "build.gradle.kts",
                        ".*", "**/.*", "*.iml"));
                spec.from(jar, c -> c.into("jars"));
                if (!ownLicense) {
                    spec.from(project.getRootProject().file("LICENSE"));
                }
            });
        });
    }
}
