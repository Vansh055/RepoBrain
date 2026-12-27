package com.repobrain.analysis.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.unit.DataSize;

@ConfigurationProperties(prefix = "repobrain.analysis")
public record AnalysisProperties(
        String workspaceRoot,
        DataSize maxFileSize,
        DataSize maxTotalSize,
        int maxFiles,
        int maxDepth,
        int resultCacheCapacity) {

    public AnalysisProperties {
        workspaceRoot = workspaceRoot == null || workspaceRoot.isBlank() ? "./workspaces" : workspaceRoot;
        maxFileSize = maxFileSize == null ? DataSize.ofMegabytes(1) : maxFileSize;
        maxTotalSize = maxTotalSize == null ? DataSize.ofMegabytes(50) : maxTotalSize;
        maxFiles = maxFiles <= 0 ? 5_000 : maxFiles;
        maxDepth = maxDepth <= 0 ? 64 : maxDepth;
        resultCacheCapacity = resultCacheCapacity <= 0 ? 16 : resultCacheCapacity;
    }
}
