package xaero.src.modrinth;

import com.google.gson.annotations.SerializedName;

public final class ModrinthDependency {
    @SerializedName("project_id")
    public String projectId;
    @SerializedName("version_id")
    public String versionId;
    @SerializedName("dependency_type")
    public String dependencyType;
}
