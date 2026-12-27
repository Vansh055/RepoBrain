package com.repobrain.analysis.discovery;

import com.repobrain.analysis.model.RepositoryDirectoryInfo;

import java.util.List;

public record FileDiscoveryResult(
        String sourcePath,
        List<DiscoveredSourceFile> files,
        List<RepositoryDirectoryInfo> directories,
        List<String> warnings) {

    public FileDiscoveryResult {
        files = List.copyOf(files);
        directories = List.copyOf(directories);
        warnings = List.copyOf(warnings);
    }
}
