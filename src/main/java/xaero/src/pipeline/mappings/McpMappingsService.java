package xaero.src.pipeline.mappings;

import net.fabricmc.mappingio.MappedElementKind;
import net.fabricmc.mappingio.format.srg.TsrgFileReader;
import net.fabricmc.mappingio.format.tiny.Tiny2FileWriter;
import net.fabricmc.mappingio.tree.MemoryMappingTree;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.Opcodes;
import xaero.src.pipeline.ArtifactPaths;
import xaero.src.pipeline.download.Downloader;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.jar.JarFile;
import java.util.zip.ZipFile;

/** Builds the 1.12.2 official -> SRG -> MCP stable_39 mappings used by Forge mods. */
public final class McpMappingsService {
    public static final String MCP_CONFIG_URL = "https://maven.minecraftforge.net/de/oceanlabs/mcp/mcp_config/1.12.2/mcp_config-1.12.2.zip";
    public static final String MCP_STABLE_URL = "https://maven.minecraftforge.net/de/oceanlabs/mcp/mcp_stable/39-1.12/mcp_stable-39-1.12.zip";

    private static final String MCP_CONFIG_ENTRY = "config/joined.tsrg";
    private static final String METHODS_ENTRY = "methods.csv";
    private static final String FIELDS_ENTRY = "fields.csv";

    private final Downloader downloader;
    private final String mcpConfigUrl;
    private final String mcpStableUrl;

    public McpMappingsService(Downloader downloader) {
        this(downloader, MCP_CONFIG_URL, MCP_STABLE_URL);
    }

    public McpMappingsService(Downloader downloader, String mcpConfigUrl, String mcpStableUrl) {
        this.downloader = downloader;
        this.mcpConfigUrl = mcpConfigUrl;
        this.mcpStableUrl = mcpStableUrl;
    }

    public Mappings prepare1122(ArtifactPaths artifacts) throws Exception {
        var clientJar = artifacts.mcDir().resolve("1.12.2-client.jar");
        return prepare1122(Files.exists(clientJar) ? clientJar : null, artifacts);
    }

    public Mappings prepare1122(Path clientJar, ArtifactPaths artifacts) throws Exception {
        var mappingsDir = artifacts.mappingsDir();
        var officialToSrg = mappingsDir.resolve("1.12.2-official-to-srg-v2.tiny");
        var srgToNamed = mappingsDir.resolve("1.12.2-srg-to-mcp-stable-39-v2.tiny");
        if (isUsable(officialToSrg) && isUsable(srgToNamed)
                && (clientJar == null || hasFieldMappings(srgToNamed))) {
            return new Mappings(officialToSrg, srgToNamed);
        }

        Files.createDirectories(mappingsDir);
        var configZip = mappingsDir.resolve("mcp_config-1.12.2.zip");
        var stableZip = mappingsDir.resolve("mcp_stable-39-1.12.zip");
        downloader.downloadIfMissing(mcpConfigUrl, configZip);
        downloader.downloadIfMissing(mcpStableUrl, stableZip);

        var joinedTsrg = mappingsDir.resolve("mcp_config-1.12.2-joined.tsrg");
        extractEntry(configZip, MCP_CONFIG_ENTRY, joinedTsrg);

        var tree = readJoinedTsrg(joinedTsrg);
        var officialToSrgNames = classNames(tree);
        var fieldDescriptors = clientJar == null ? new FieldDescriptors(Map.of(), Map.of())
                : readFieldDescriptors(clientJar, tree, officialToSrgNames);
        writeOfficialToSrg(tree, officialToSrgNames, fieldDescriptors.official(), officialToSrg);
        writeSrgToNamed(tree, stableZip, officialToSrgNames, fieldDescriptors.srg(), srgToNamed);
        return new Mappings(officialToSrg, srgToNamed);
    }

    private static boolean isUsable(Path path) throws IOException {
        return Files.exists(path) && Files.size(path) > 0;
    }

    private static boolean hasFieldMappings(Path path) throws IOException {
        try (var lines = Files.lines(path, StandardCharsets.UTF_8)) {
            return lines.anyMatch(line -> line.startsWith("\tf\t"));
        }
    }

    private static void extractEntry(Path zipPath, String entryName, Path target) throws IOException {
        if (isUsable(target)) {
            return;
        }
        try (var zip = new ZipFile(zipPath.toFile())) {
            var entry = zip.getEntry(entryName);
            if (entry == null) {
                throw new IOException("Missing " + entryName + " in " + zipPath);
            }
            Files.createDirectories(target.getParent());
            try (var input = zip.getInputStream(entry)) {
                Files.copy(input, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
        }
    }

    private static MemoryMappingTree readJoinedTsrg(Path joinedTsrg) throws IOException {
        var tree = new MemoryMappingTree();
        try (var reader = Files.newBufferedReader(joinedTsrg, StandardCharsets.UTF_8)) {
            TsrgFileReader.read(reader, "official", "srg", tree);
        }
        return tree;
    }

    private static Map<String, String> classNames(MemoryMappingTree tree) {
        var names = new HashMap<String, String>();
        for (var mapping : tree.getClasses()) {
            var srgName = mapping.getDstName(0);
            if (srgName != null) {
                names.put(mapping.getSrcName(), srgName);
            }
        }
        return names;
    }

    private static void writeOfficialToSrg(
            MemoryMappingTree tree,
            Map<String, String> officialToSrg,
            Map<String, String> fieldDescriptors,
            Path output
    ) throws IOException {
        try (var writer = new Tiny2FileWriter(Files.newBufferedWriter(output, StandardCharsets.UTF_8), false)) {
            writer.visitHeader();
            writer.visitNamespaces("official", List.of("srg"));
            if (!writer.visitContent()) {
                return;
            }

            for (var classMapping : tree.getClasses()) {
                var officialClass = classMapping.getSrcName();
                var srgClass = classMapping.getDstName(0);
                if (srgClass == null || !writer.visitClass(officialClass)) {
                    continue;
                }
                writer.visitDstName(MappedElementKind.CLASS, 0, srgClass);
                if (!writer.visitElementContent(MappedElementKind.CLASS)) {
                    continue;
                }

                for (var field : classMapping.getFields()) {
                    var descriptor = fieldDescriptors.get(memberKey(officialClass, field.getSrcName()));
                    var srgName = field.getDstName(0);
                    if (descriptor == null || srgName == null || !writer.visitField(field.getSrcName(), descriptor)) {
                        continue;
                    }
                    writer.visitDstName(MappedElementKind.FIELD, 0, srgName);
                    writer.visitDstDesc(MappedElementKind.FIELD, 0, mapDescriptor(descriptor, officialToSrg));
                    writer.visitElementContent(MappedElementKind.FIELD);
                }

                for (var method : classMapping.getMethods()) {
                    var srgName = method.getDstName(0);
                    var descriptor = method.getSrcDesc();
                    if (srgName == null || descriptor == null || !writer.visitMethod(method.getSrcName(), descriptor)) {
                        continue;
                    }
                    writer.visitDstName(MappedElementKind.METHOD, 0, srgName);
                    writer.visitDstDesc(MappedElementKind.METHOD, 0, mapDescriptor(descriptor, officialToSrg));
                    writer.visitElementContent(MappedElementKind.METHOD);
                }
            }
            writer.visitEnd();
        }
    }

    private static void writeSrgToNamed(
            MemoryMappingTree tree,
            Path stableZip,
            Map<String, String> officialToSrg,
            Map<String, String> fieldDescriptors,
            Path output
    ) throws IOException {
        var stableNames = loadStableNames(stableZip);
        try (var writer = new Tiny2FileWriter(Files.newBufferedWriter(output, StandardCharsets.UTF_8), false)) {
            writer.visitHeader();
            writer.visitNamespaces("srg", List.of("named"));
            if (!writer.visitContent()) {
                return;
            }

            for (var classMapping : tree.getClasses()) {
                var srgClass = classMapping.getDstName(0);
                if (srgClass == null || !writer.visitClass(srgClass)) {
                    continue;
                }
                writer.visitDstName(MappedElementKind.CLASS, 0, srgClass);
                if (!writer.visitElementContent(MappedElementKind.CLASS)) {
                    continue;
                }

                for (var field : classMapping.getFields()) {
                    var srgName = field.getDstName(0);
                    if (srgName == null) {
                        continue;
                    }
                    var descriptor = fieldDescriptors.get(memberKey(srgClass, srgName));
                    if (descriptor == null || !writer.visitField(srgName, descriptor)) {
                        continue;
                    }
                    writer.visitDstName(MappedElementKind.FIELD, 0, stableNames.getOrDefault(srgName, srgName));
                    writer.visitDstDesc(MappedElementKind.FIELD, 0, descriptor);
                    writer.visitElementContent(MappedElementKind.FIELD);
                }

                for (var method : classMapping.getMethods()) {
                    var srgName = method.getDstName(0);
                    var srgDescriptor = mapDescriptor(method.getSrcDesc(), officialToSrg);
                    if (srgName == null || !writer.visitMethod(srgName, srgDescriptor)) {
                        continue;
                    }
                    writer.visitDstName(MappedElementKind.METHOD, 0, stableNames.getOrDefault(srgName, srgName));
                    writer.visitDstDesc(MappedElementKind.METHOD, 0, srgDescriptor);
                    writer.visitElementContent(MappedElementKind.METHOD);
                }
            }
            writer.visitEnd();
        }
    }

    private static FieldDescriptors readFieldDescriptors(
            Path clientJar,
            MemoryMappingTree tree,
            Map<String, String> officialToSrg
    ) throws IOException {
        var official = new HashMap<String, String>();
        var srg = new HashMap<String, String>();
        try (var jar = new JarFile(clientJar.toFile())) {
            var entries = jar.entries();
            while (entries.hasMoreElements()) {
                var entry = entries.nextElement();
                if (entry.isDirectory() || !entry.getName().endsWith(".class")) {
                    continue;
                }
                try (var input = jar.getInputStream(entry)) {
                    new ClassReader(input).accept(new ClassVisitor(Opcodes.ASM9) {
                        private String owner;

                        @Override
                        public void visit(
                                int version,
                                int access,
                                String name,
                                String signature,
                                String superName,
                                String[] interfaces
                        ) {
                            owner = name;
                        }

                        @Override
                        public FieldVisitor visitField(
                                int access,
                                String name,
                                String descriptor,
                                String signature,
                                Object value
                        ) {
                            var classMapping = tree.getClass(owner);
                            if (classMapping == null) {
                                return null;
                            }
                            var fieldMapping = classMapping.getField(name, null);
                            if (fieldMapping == null) {
                                return null;
                            }
                            var srgOwner = classMapping.getDstName(0);
                            var srgName = fieldMapping.getDstName(0);
                            if (srgOwner == null || srgName == null) {
                                return null;
                            }
                            official.put(memberKey(owner, name), descriptor);
                            srg.put(memberKey(srgOwner, srgName), mapDescriptor(descriptor, officialToSrg));
                            return null;
                        }
                    }, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
                }
            }
        }
        return new FieldDescriptors(official, srg);
    }

    private static String memberKey(String owner, String name) {
        return owner + '\u0000' + name;
    }

    private static Map<String, String> loadStableNames(Path stableZip) throws IOException {
        var names = new HashMap<String, String>();
        try (var zip = new ZipFile(stableZip.toFile())) {
            loadCsvNames(zip, METHODS_ENTRY, names);
            loadCsvNames(zip, FIELDS_ENTRY, names);
        }
        return names;
    }

    private static void loadCsvNames(ZipFile zip, String entryName, Map<String, String> names) throws IOException {
        var entry = zip.getEntry(entryName);
        if (entry == null) {
            throw new IOException("Missing " + entryName + " in " + zip.getName());
        }
        try (var input = zip.getInputStream(entry);
             var reader = new BufferedReader(new java.io.InputStreamReader(input, StandardCharsets.UTF_8))) {
            var header = reader.readLine();
            if (header == null) {
                throw new IOException("Empty " + entryName + " in " + zip.getName());
            }
            String line;
            while ((line = reader.readLine()) != null) {
                var firstComma = line.indexOf(',');
                if (firstComma <= 0) {
                    continue;
                }
                var secondComma = line.indexOf(',', firstComma + 1);
                if (secondComma <= firstComma + 1) {
                    continue;
                }
                var srgName = line.substring(0, firstComma);
                var namedName = line.substring(firstComma + 1, secondComma);
                if (!namedName.isBlank()) {
                    names.put(srgName, namedName);
                }
            }
        }
    }

    private static String mapDescriptor(String descriptor, Map<String, String> classNames) {
        if (descriptor == null) {
            return null;
        }
        var out = new StringBuilder(descriptor.length());
        var cursor = 0;
        while (cursor < descriptor.length()) {
            var next = descriptor.charAt(cursor);
            if (next != 'L') {
                out.append(next);
                cursor++;
                continue;
            }
            var end = descriptor.indexOf(';', cursor);
            if (end < 0) {
                throw new IllegalArgumentException("Invalid JVM descriptor: " + descriptor);
            }
            var className = descriptor.substring(cursor + 1, end);
            out.append('L').append(classNames.getOrDefault(className, className)).append(';');
            cursor = end + 1;
        }
        return out.toString();
    }

    public record Mappings(Path officialToSrgTiny, Path srgToNamedTiny) {
    }

    private record FieldDescriptors(Map<String, String> official, Map<String, String> srg) {
    }
}
