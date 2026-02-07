package xaero.src.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class FilesUtil {
    private FilesUtil() {}

    public static List<Path> listJars(Path root) throws IOException {
        List<Path> jars = new ArrayList<>();
        if (root == null || !Files.exists(root)) {
            return jars;
        }
        try (var stream = Files.walk(root)) {
            stream.filter(p -> p.toString().endsWith(".jar"))
                    .forEach(jars::add);
        }
        return jars;
    }
}
