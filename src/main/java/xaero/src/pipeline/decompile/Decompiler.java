package xaero.src.pipeline.decompile;

import net.fabricmc.fernflower.api.IFabricJavadocProvider;
import net.fabricmc.loom.decompilers.vineflower.TinyJavadocProvider;
import net.fabricmc.loom.util.FileSystemUtil;
import org.jetbrains.java.decompiler.main.Fernflower;
import org.jetbrains.java.decompiler.main.decompiler.PrintStreamLogger;
import org.jetbrains.java.decompiler.main.extern.IFernflowerPreferences;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class Decompiler {
    private static final PrintStream NULL_LOGGER = new PrintStream(OutputStream.nullOutputStream());
    private static final Logger log = LoggerFactory.getLogger(Decompiler.class);

    public void decompileJar(Path inputJar, Path outputJar, List<Path> classpath, Path mappingsTiny) throws Exception {
        if (Files.exists(outputJar) && Files.size(outputJar) > 22) {
            log.debug("decompile cache hit: {}", outputJar);
            return;
        }
        if (Files.exists(outputJar)) {
            Files.delete(outputJar);
        }
        Files.createDirectories(outputJar.getParent());

        Map<String, Object> options = new HashMap<>();
        options.put(IFernflowerPreferences.INDENT_STRING, "\t");
        options.put(IFernflowerPreferences.DECOMPILE_GENERIC_SIGNATURES, "1");
        options.put(IFernflowerPreferences.BYTECODE_SOURCE_MAPPING, "1");
        options.put(IFernflowerPreferences.REMOVE_SYNTHETIC, "1");
        options.put(IFernflowerPreferences.LOG_LEVEL, "trace");
        options.put(IFernflowerPreferences.THREADS, Integer.toString(Math.max(1, Runtime.getRuntime().availableProcessors() - 1)));
        options.put(IFernflowerPreferences.PATTERN_MATCHING, "1");
        options.put(IFernflowerPreferences.TRY_LOOP_FIX, "1");

        if (mappingsTiny != null) {
            options.put(IFabricJavadocProvider.PROPERTY_NAME, new TinyJavadocProvider(mappingsTiny.toFile(), "named"));
        }

        log.info("decompile {} -> {}", inputJar.getFileName(), outputJar.getFileName());
        try (FileSystemUtil.Delegate decompiledJar = FileSystemUtil.getJarFileSystem(outputJar, true)) {
            Path targetRoot = decompiledJar.get().getRootDirectories().iterator().next();
            Fernflower ff = new Fernflower(new FFResultSaver(targetRoot), options, new PrintStreamLogger(NULL_LOGGER));

            for (Path cp : classpath) {
                ff.addLibrary(cp.toFile());
            }

            ff.addSource(inputJar.toFile());
            ff.decompileContext();
            ff.clearContext();
        }
    }
}
