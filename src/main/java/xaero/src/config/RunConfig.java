package xaero.src.config;

import com.google.gson.*;
import org.eclipse.jgit.transport.URIish;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.List;

public record RunConfig(Path repoDirectory, List<String> mcVersions, boolean refreshCache, URIish gitRemoteUrl) {
    public static RunConfig read(Path file) throws IOException {
        var gson = new GsonBuilder().setStrictness(Strictness.STRICT).create();
        try (var reader = Files.newBufferedReader(file)) {
            var json = gson.fromJson(reader, JsonObject.class);
            if (json == null) {
                throw new IllegalArgumentException("Expected a JSON object");
            }
            var repo = Path.of(requiredString(json.get("repo_directory"), "repo_directory"));
            var versions = json.get("mc_versions");
            if (versions == null || !versions.isJsonArray() || versions.getAsJsonArray().isEmpty()) {
                throw new IllegalArgumentException("mc_versions must be a nonempty array of version strings");
            }
            var selected = new LinkedHashSet<String>();
            for (var entry : versions.getAsJsonArray()) {
                var version = requiredString(entry, "mc_versions entry");
                if (!selected.add(version)) {
                    throw new IllegalArgumentException("Duplicate Minecraft version " + version);
                }
            }
            var refresh = json.get("refresh_cache");
            if (refresh == null || !refresh.isJsonPrimitive() || !refresh.getAsJsonPrimitive().isBoolean()) {
                throw new IllegalArgumentException("refresh_cache must be a boolean");
            }
            var remote = json.get("git_remote_url");
            var url = remote == null || remote.isJsonNull() ? null : new URIish(requiredString(remote, "git_remote_url"));
            return new RunConfig(file.toAbsolutePath().resolveSibling(repo).normalize(),
                    List.copyOf(selected), refresh.getAsBoolean(), url);
        } catch (JsonParseException | IllegalArgumentException | URISyntaxException e) {
            throw new IOException("Invalid run config " + file + ": " + e.getMessage(), e);
        }
    }

    private static String requiredString(JsonElement value, String field) {
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()
                || value.getAsString().isBlank()) {
            throw new IllegalArgumentException(field + " must be a nonempty string");
        }
        return value.getAsString();
    }
}
