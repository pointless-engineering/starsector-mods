package engineering.pointless.starsector.gradle;

import java.util.Arrays;
import org.gradle.api.provider.ListProperty;

/**
 * The {@code starsectorMod { }} block in a mod's build.gradle.kts.
 */
public abstract class StarsectorModExtension {
    /** IDs of installed mods whose jars this mod compiles against. */
    public abstract ListProperty<String> getCompileAgainst();

    /**
     * Compiles against the mods with these mod IDs (the {@code id} in their
     * mod_info.json), for example {@code compileAgainst("lunalib")}. A mod
     * built from source (another project of this build, or a mod project of an
     * included build) is used as a project dependency; any other ID is looked
     * up among the game's installed mods and their jars are used. This doesn't
     * add a runtime dependency: declare that in mod_info.json.
     */
    public void compileAgainst(String... modIds) {
        getCompileAgainst().addAll(Arrays.asList(modIds));
    }
}
