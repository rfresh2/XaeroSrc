package xaero.src.pipeline.download;

import net.fabricmc.loader.api.Version;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import xaero.src.util.VersionParser;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

public final class XaerolibBundledResolver {
    private static final String BUNDLED_PREFIX = "META-INF/jars/";
    private static final String XAEROLIB_PREFIX = "xaerolib-fabric-";
    private static final String JAR_SUFFIX = ".jar";
    private static final Logger log = LoggerFactory.getLogger(XaerolibBundledResolver.class);

    private XaerolibBundledResolver() {
    }

    public static Resolution resolve(List<Path> modJars, Path outputDir) throws IOException {
        List<Candidate> candidates = new ArrayList<>();
        for (Path jar : modJars) {
            if (jar == null || !Files.exists(jar)) {
                continue;
            }
            candidates.addAll(findCandidates(jar));
        }
        if (candidates.isEmpty()) {
            log.debug("no bundled xaerolib jars found");
            return null;
        }

        candidates.sort(Comparator.comparing((Candidate c) -> c.version));
        Candidate best = candidates.get(candidates.size() - 1);
        log.info("using bundled xaerolib {} from {}", best.xaerolibVersion, best.sourceJar.getFileName());

        Files.createDirectories(outputDir);
        Path output = outputDir.resolve(best.fileName);
        if (!Files.exists(output)) {
            try (JarFile jarFile = new JarFile(best.sourceJar.toFile())) {
                JarEntry entry = jarFile.getJarEntry(best.entryName);
                if (entry == null) {
                    return null;
                }
                try (InputStream in = jarFile.getInputStream(entry);
                     OutputStream out = Files.newOutputStream(output)) {
                    in.transferTo(out);
                }
            }
        }

        return new Resolution(best.xaerolibVersion, output);
    }

    private static List<Candidate> findCandidates(Path jarPath) throws IOException {
        List<Candidate> candidates = new ArrayList<>();
        try (JarFile jarFile = new JarFile(jarPath.toFile())) {
            var entries = jarFile.entries();
            while (entries.hasMoreElements()) {
                JarEntry entry = entries.nextElement();
                if (entry.isDirectory()) {
                    continue;
                }
                String name = entry.getName();
                if (!name.startsWith(BUNDLED_PREFIX) || !name.endsWith(JAR_SUFFIX)) {
                    continue;
                }
                String fileName = name.substring(BUNDLED_PREFIX.length());
                if (!fileName.startsWith(XAEROLIB_PREFIX)) {
                    continue;
                }
                String xaerolibVersion = parseXaerolibVersion(fileName);
                if (xaerolibVersion == null) {
                    continue;
                }
                Version parsedVersion = VersionParser.parse(xaerolibVersion);
                candidates.add(new Candidate(jarPath, name, fileName, xaerolibVersion, parsedVersion));
            }
        }
        return candidates;
    }

    private static String parseXaerolibVersion(String fileName) {
        if (!fileName.startsWith(XAEROLIB_PREFIX) || !fileName.endsWith(JAR_SUFFIX)) {
            return null;
        }
        String trimmed = fileName.substring(XAEROLIB_PREFIX.length(), fileName.length() - JAR_SUFFIX.length());
        int lastDash = trimmed.lastIndexOf('-');
        if (lastDash <= 0 || lastDash == trimmed.length() - 1) {
            return null;
        }
        return trimmed.substring(lastDash + 1);
    }

    public record Resolution(String version, Path jarPath) {
        public Resolution {
            Objects.requireNonNull(version, "version");
            Objects.requireNonNull(jarPath, "jarPath");
        }
    }

    private record Candidate(Path sourceJar, String entryName, String fileName, String xaerolibVersion, Version version) {
    }
}
