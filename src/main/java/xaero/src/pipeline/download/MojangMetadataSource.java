package xaero.src.pipeline.download;

import xaero.src.pipeline.download.MojangMetadata.VersionDetails;
import xaero.src.pipeline.download.MojangMetadata.VersionManifest;
import xaero.src.pipeline.download.MojangMetadata.VersionRef;

public interface MojangMetadataSource {
    VersionManifest fetchManifest() throws Exception;
    VersionDetails fetchVersionDetails(VersionRef ref) throws Exception;
}
