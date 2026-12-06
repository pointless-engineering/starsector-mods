package engineering.pointless.starsector.gradle;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.ConfigurableFileCollection;
import org.gradle.api.file.FileVisitDetails;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.tasks.InputFiles;
import org.gradle.api.tasks.OutputFile;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.SkipWhenEmpty;
import org.gradle.api.tasks.TaskAction;

/**
 * Fails if any compiled class references {@code java.lang.reflect}.
 *
 * <p>Starsector's mod classloader refuses to load such classes and throws a
 * SecurityException at runtime, although they compile cleanly. Every class or
 * member reference in a class file is spelled out in a UTF-8 entry of its
 * constant pool, so the check looks for {@code java/lang/reflect} there. That
 * is what {@code javap -v ... | grep java/lang/reflect} found before. Naming a
 * reflect class in a string literal, in dotted form, is allowed: that's the
 * usual workaround with MethodHandles.
 */
public abstract class ReflectCheckTask extends DefaultTask {
    private static final String FORBIDDEN = "java/lang/reflect";

    @InputFiles
    @SkipWhenEmpty
    @PathSensitive(PathSensitivity.RELATIVE)
    public abstract ConfigurableFileCollection getClasses();

    /** Written when the check passes, so that Gradle can skip an unchanged check. */
    @OutputFile
    public abstract RegularFileProperty getReport();

    @TaskAction
    public void check() throws IOException {
        List<String> problems = new ArrayList<>();
        int[] count = {0};
        getClasses().getAsFileTree().matching(p -> p.include("**/*.class")).visit((FileVisitDetails d) -> {
            if (d.isDirectory()) {
                return;
            }
            count[0]++;
            try {
                Set<String> hits = reflectConstants(d.getFile());
                if (!hits.isEmpty()) {
                    problems.add(d.getRelativePath().getPathString() + ": " + hits);
                }
            } catch (IOException e) {
                throw new GradleException("Couldn't read " + d.getFile() + ": " + e.getMessage(), e);
            }
        });
        if (!problems.isEmpty()) {
            throw new GradleException("These classes reference java.lang.reflect, which Starsector's mod classloader"
                    + " rejects at runtime. Use MethodHandles instead and name reflect classes only in strings:\n  "
                    + String.join("\n  ", problems));
        }
        File report = getReport().get().getAsFile();
        Files.createDirectories(report.getParentFile().toPath());
        Files.writeString(report.toPath(), "No java.lang.reflect references in " + count[0] + " classes.\n");
    }

    /** Returns the constant-pool UTF-8 entries of a class file that mention java/lang/reflect. */
    static Set<String> reflectConstants(File classFile) throws IOException {
        Set<String> hits = new TreeSet<>();
        try (InputStream raw = Files.newInputStream(classFile.toPath());
                DataInputStream in = new DataInputStream(new BufferedInputStream(raw))) {
            if (in.readInt() != 0xCAFEBABE) {
                throw new IOException("not a class file");
            }
            in.readUnsignedShort(); // minor version
            in.readUnsignedShort(); // major version
            int count = in.readUnsignedShort();
            for (int i = 1; i < count; i++) {
                int tag = in.readUnsignedByte();
                switch (tag) {
                    case 1 -> { // Utf8
                        String s = in.readUTF();
                        if (s.contains(FORBIDDEN)) {
                            hits.add(s);
                        }
                    }
                    case 3, 4 -> in.skipNBytes(4); // Integer, Float
                    case 5, 6 -> { // Long, Double take two slots
                        in.skipNBytes(8);
                        i++;
                    }
                    case 7, 8, 16, 19, 20 -> in.skipNBytes(2); // Class, String, MethodType, Module, Package
                    case 9, 10, 11, 12, 17, 18 -> in.skipNBytes(4); // refs, NameAndType, Dynamic, InvokeDynamic
                    case 15 -> in.skipNBytes(3); // MethodHandle
                    default -> throw new IOException("unknown constant pool tag " + tag);
                }
            }
        }
        return hits;
    }
}
