package xaero.src.pipeline.download;

import xaero.src.pipeline.download.MojangMetadata.Download;
import xaero.src.pipeline.download.MojangMetadata.Library;
import xaero.src.pipeline.download.MojangMetadata.LibraryDownloads;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class LibraryResolver {
    private LibraryResolver() {}

    public static List<LibraryDownload> resolveDownloads(List<Library> libraries) {
        if (libraries == null) {
            return Collections.emptyList();
        }
        List<LibraryDownload> downloads = new ArrayList<>();
        for (Library library : libraries) {
            LibraryDownloads libs = library.downloads;
            if (libs == null || libs.artifact == null) {
                continue;
            }
            Download artifact = libs.artifact;
            if (artifact.url == null) {
                continue;
            }
            String path = derivePathFromUrl(artifact.url);
            downloads.add(new LibraryDownload(library.name, artifact.url, artifact.sha1, path));
        }
        return downloads;
    }

    private static String derivePathFromUrl(String url) {
        int idx = url.indexOf("/libraries/");
        if (idx >= 0) {
            return url.substring(idx + "/libraries/".length());
        }
        int slash = url.lastIndexOf('/');
        return slash >= 0 ? url.substring(slash + 1) : url;
    }
}
