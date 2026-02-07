package xaero.src.pipeline.download;

import com.google.gson.annotations.SerializedName;

import java.util.List;
import java.util.Map;

public final class MojangMetadata {
    private MojangMetadata() {}

    public static final class VersionManifest {
        public List<VersionRef> versions;
    }

    public static final class VersionRef {
        public String id;
        public String url;
    }

    public static final class VersionDetails {
        public Downloads downloads;
        @SerializedName("assetIndex")
        public AssetIndex assetIndex;
        public List<Library> libraries;
        @SerializedName("javaVersion")
        public JavaVersion javaVersion;
    }

    public static final class Downloads {
        public Download client;
        public Download server;
        @SerializedName("client_mappings")
        public Download clientMappings;
        @SerializedName("server_mappings")
        public Download serverMappings;
    }

    public static final class Download {
        public String sha1;
        public String url;
        public long size;
    }

    public static final class AssetIndex {
        public String id;
        public String url;
        public String sha1;
        public long size;
    }

    public static final class JavaVersion {
        @SerializedName("majorVersion")
        public int majorVersion;
    }

    public static final class Library {
        public String name;
        public LibraryDownloads downloads;
        public List<Rule> rules;
        public Map<String, String> natives;
        public Extract extract;
    }

    public static final class LibraryDownloads {
        public Download artifact;
        public Map<String, Download> classifiers;
    }

    public static final class Rule {
        public String action;
        public Os os;
    }

    public static final class Os {
        public String name;
    }

    public static final class Extract {
        public List<String> exclude;
    }
}
