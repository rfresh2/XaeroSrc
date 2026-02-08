package xaero.src.modrinth;

import com.google.gson.annotations.SerializedName;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;

public final class ModrinthVersion {
    public String id;
    public String name;
    @SerializedName("version_number")
    public String versionNumber;
    @SerializedName("version_type")
    public String versionType;
    @SerializedName("date_published")
    public String datePublished;
    @SerializedName("game_versions")
    public List<String> gameVersions;
    public List<String> loaders;
    public List<ModrinthFile> files;
    public List<ModrinthDependency> dependencies;

    public Instant publishedInstant() {
        return OffsetDateTime.parse(datePublished).toInstant();
    }

    public ModrinthFile primaryFile() {
        if (files == null || files.isEmpty()) {
            return null;
        }
        for (ModrinthFile file : files) {
            if (file.primary) {
                return file;
            }
        }
        return files.getFirst();
    }
}
