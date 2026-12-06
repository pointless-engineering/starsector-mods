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
     * Compiles against the jars of the installed mods with these mod IDs (the
     * {@code id} in their mod_info.json), for example
     * {@code compileAgainst("lunalib")}. This doesn't add a runtime dependency:
     * declare that in mod_info.json.
     */
    public void compileAgainst(String... modIds) {
        getCompileAgainst().addAll(Arrays.asList(modIds));
    }
}
