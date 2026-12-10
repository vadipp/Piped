import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/** Preserve every baseline entry except explicitly compiled replacements. */
public final class JarOverlay {
    public static void main(String[] args) throws Exception {
        Path classes = Path.of(args[2]);
        Map<String, Path> replacements = new HashMap<>();
        try (var paths = Files.walk(classes)) {
            paths.filter(Files::isRegularFile).forEach(path ->
                    replacements.put(classes.relativize(path).toString().replace('\\', '/'), path));
        }
        try (var original = new ZipFile(args[0]);
             var output = new ZipOutputStream(Files.newOutputStream(Path.of(args[1])))) {
            var entries = original.entries();
            while (entries.hasMoreElements()) {
                var entry = entries.nextElement();
                if (replacements.containsKey(entry.getName())) continue;
                var copy = new ZipEntry(entry.getName());
                copy.setTime(entry.getTime());
                output.putNextEntry(copy);
                try (var input = original.getInputStream(entry)) { input.transferTo(output); }
                output.closeEntry();
            }
            for (var replacement : replacements.entrySet()) {
                var entry = new ZipEntry(replacement.getKey());
                entry.setTime(0);
                output.putNextEntry(entry);
                Files.copy(replacement.getValue(), output);
                output.closeEntry();
            }
        }
        int unchanged = 0;
        try (var original = new ZipFile(args[0]); var patched = new ZipFile(args[1])) {
            var entries = original.entries();
            while (entries.hasMoreElements()) {
                var entry = entries.nextElement();
                if (replacements.containsKey(entry.getName())) continue;
                try (var before = original.getInputStream(entry);
                     var after = patched.getInputStream(patched.getEntry(entry.getName()))) {
                    if (!Arrays.equals(before.readAllBytes(), after.readAllBytes()))
                        throw new AssertionError("Unexpected changed entry: " + entry.getName());
                }
                unchanged++;
            }
        }
        System.out.println("Verified unchanged baseline entries=" + unchanged
                + " compiled replacements=" + replacements.size());
    }
}
