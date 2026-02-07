package xaero.src.pipeline.remap;

import net.fabricmc.tinyremapper.OutputConsumerPath;
import net.fabricmc.tinyremapper.TinyRemapper;
import net.fabricmc.tinyremapper.TinyUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;

public final class Remapper {
    private static final Pattern MC_LV_PATTERN = Pattern.compile("\\$\\$\\d+");
    private static final Logger log = LoggerFactory.getLogger(Remapper.class);

    public void remapJar(Path inputJar, Path outputJar, Path mappingsTiny, List<Path> classpath) throws Exception {
        remapJar(inputJar, outputJar, mappingsTiny, "intermediary", "named", classpath);
    }

    public void remapJar(Path inputJar, Path outputJar, Path mappingsTiny, String fromNs, String toNs, List<Path> classpath) throws Exception {
        if (Files.exists(outputJar) && Files.size(outputJar) > 22) {
            log.debug("remap cache hit: {}", outputJar);
            return;
        }
        if (Files.exists(outputJar)) {
            Files.delete(outputJar);
        }
        Files.createDirectories(outputJar.getParent());

        log.info("remap {} -> {}", inputJar.getFileName(), outputJar.getFileName());
        TinyRemapper remapper = TinyRemapper.newRemapper()
                .renameInvalidLocals(true)
                .rebuildSourceFilenames(true)
                .invalidLvNamePattern(MC_LV_PATTERN)
                .inferNameFromSameLvIndex(true)
                .fixPackageAccess(true)
                .withMappings(TinyUtils.createTinyMappingProvider(mappingsTiny, fromNs, toNs))
                .build();

        for (Path cp : classpath) {
            remapper.readClassPath(cp);
        }
        remapper.readInputs(inputJar);

        try (OutputConsumerPath consumer = new OutputConsumerPath.Builder(outputJar).build()) {
            remapper.apply(consumer, remapper.createInputTag());
        } finally {
            remapper.finish();
        }
    }
}
