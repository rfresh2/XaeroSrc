package xaero.src.pipeline.mappings;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import xaero.src.pipeline.ArtifactPaths;
import xaero.src.testutil.InMemoryDownloader;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Map;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertTrue;

public class McpMappingsServiceTest {

    @Test
    public void buildsOfficialToSrgAndSrgToStableMappings() throws Exception {
        var configUrl = "https://example.test/mcp-config.zip";
        var stableUrl = "https://example.test/mcp-stable.zip";
        var downloader = new InMemoryDownloader()
                .put(configUrl, zip(Map.of(
                        "config/joined.tsrg", "a/A net/minecraft/Test\n\tb field_1_a\n\ta ()V func_1_a\n"
                )))
                .put(stableUrl, zip(Map.of(
                        "methods.csv", "searge,name,side,desc\nfunc_1_a,namedMethod,0,\n",
                        "fields.csv", "searge,name,side,desc\nfield_1_a,namedField,0,\n"
                )));
        var output = Files.createTempDirectory("mcp-mappings-service-test");
        var clientJar = output.resolve("client.jar");
        writeClientJar(clientJar);

        var mappings = new McpMappingsService(downloader, configUrl, stableUrl)
                .prepare1122(clientJar, new ArtifactPaths(output));

        var officialToSrg = Files.readString(mappings.officialToSrgTiny());
        var srgToNamed = Files.readString(mappings.srgToNamedTiny());
        assertTrue(officialToSrg.contains("c\ta/A\tnet/minecraft/Test"));
        assertTrue(officialToSrg.contains("m\t()V\ta\tfunc_1_a"));
        assertTrue(officialToSrg.contains("f\tI\tb\tfield_1_a"));
        assertTrue(srgToNamed.contains("c\tnet/minecraft/Test\tnet/minecraft/Test"));
        assertTrue(srgToNamed.contains("f\tI\tfield_1_a\tnamedField"));
        assertTrue(srgToNamed.contains("m\t()V\tfunc_1_a\tnamedMethod"));
    }

    private static byte[] zip(Map<String, String> entries) throws Exception {
        try (var output = new ByteArrayOutputStream();
             var zip = new ZipOutputStream(output)) {
            for (var entry : entries.entrySet()) {
                zip.putNextEntry(new ZipEntry(entry.getKey()));
                zip.write(entry.getValue().getBytes(StandardCharsets.UTF_8));
                zip.closeEntry();
            }
            zip.finish();
            return output.toByteArray();
        }
    }

    private static void writeClientJar(java.nio.file.Path output) throws Exception {
        var writer = new ClassWriter(0);
        writer.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "a/A", null, "java/lang/Object", null);
        writer.visitField(Opcodes.ACC_PUBLIC, "b", "I", null, null).visitEnd();
        writer.visitEnd();

        try (var stream = Files.newOutputStream(output);
             var jar = new JarOutputStream(stream)) {
            jar.putNextEntry(new JarEntry("a/A.class"));
            jar.write(writer.toByteArray());
            jar.closeEntry();
        }
    }
}
