package com.repobrain.analysis.discovery;

import java.nio.file.Path;

public record DiscoveredSourceFile(String relativePath, Path sourcePath, long sizeBytes) {
}
