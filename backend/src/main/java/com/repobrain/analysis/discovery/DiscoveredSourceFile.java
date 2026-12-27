package com.repobrain.analysis.discovery;

import java.nio.file.Path;

public record DiscoveredSourceFile(String relativePath, Path sourcePath, Path sourceRoot, long sizeBytes) {
}
