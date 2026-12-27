package com.repobrain.analysis.discovery;

import com.repobrain.analysis.config.AnalysisProperties;
import com.repobrain.analysis.filter.RepositoryFileFilter;
import com.repobrain.analysis.model.RepositoryDirectoryInfo;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class RepositoryFileDiscovery {

    private final AnalysisProperties properties;
    private final RepositoryFileFilter fileFilter;

    public RepositoryFileDiscovery(AnalysisProperties properties, RepositoryFileFilter fileFilter) {
        this.properties = properties;
        this.fileFilter = fileFilter;
    }

    public FileDiscoveryResult discover(String sourcePath) {
        Path requestedPath = validateRelativePath(sourcePath);
        try {
            Path workspace = Path.of(properties.workspaceRoot()).toAbsolutePath().normalize().toRealPath();
            Path source = workspace.resolve(requestedPath).normalize();
            if (!source.startsWith(workspace)) {
                throw new InvalidAnalysisSourcePathException();
            }
            Path realSource = source.toRealPath();
            if (!realSource.startsWith(workspace)) {
                throw new InvalidAnalysisSourcePathException();
            }
            if (!Files.isDirectory(realSource) || !Files.isReadable(realSource)) {
                throw new AnalysisSourceNotFoundException();
            }
            return walk(realSource, workspace);
        } catch (InvalidAnalysisSourcePathException | AnalysisSourceNotFoundException exception) {
            throw exception;
        } catch (IOException exception) {
            throw new AnalysisSourceNotFoundException();
        }
    }

    private Path validateRelativePath(String sourcePath) {
        if (sourcePath == null || sourcePath.isBlank()) {
            throw new InvalidAnalysisSourcePathException();
        }
        try {
            Path path = Path.of(sourcePath.trim());
            if (path.isAbsolute()) {
                throw new InvalidAnalysisSourcePathException();
            }
            for (Path segment : path) {
                if (segment.toString().equals("..")) {
                    throw new InvalidAnalysisSourcePathException();
                }
            }
            return path.normalize();
        } catch (InvalidPathException exception) {
            throw new InvalidAnalysisSourcePathException();
        }
    }

    private FileDiscoveryResult walk(Path root, Path workspace) throws IOException {
        List<DiscoveredSourceFile> files = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        Map<String, DirectoryCounts> directoryCounts = new HashMap<>();
        directoryCounts.put(".", new DirectoryCounts());

        Files.walkFileTree(root, Set.of(), properties.maxDepth(), new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path directory, BasicFileAttributes attributes) {
                if (!directory.equals(root)
                        && fileFilter.shouldIgnoreDirectory(directory.getFileName().toString())) {
                    return FileVisitResult.SKIP_SUBTREE;
                }
                String relative = relative(root, directory);
                directoryCounts.putIfAbsent(relative, new DirectoryCounts());
                if (!relative.equals(".")) {
                    DirectoryCounts parent = directoryCounts.get(relativeParent(relative));
                    if (parent != null) {
                        parent.directories++;
                    }
                }
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) {
                if (attributes.isDirectory()) {
                    warnings.add("Maximum directory depth reached; deeper content was not scanned.");
                    return FileVisitResult.CONTINUE;
                }
                if (!attributes.isRegularFile() || fileFilter.shouldIgnoreFile(file)) {
                    return FileVisitResult.CONTINUE;
                }
                if (files.size() >= properties.maxFiles()) {
                    warnings.add("Maximum file count reached; remaining files were not scanned.");
                    return FileVisitResult.TERMINATE;
                }
                String relative = relative(root, file);
                files.add(new DiscoveredSourceFile(relative, file, root, attributes.size()));
                DirectoryCounts parent = directoryCounts.get(relativeParent(relative));
                if (parent != null) {
                    parent.files++;
                }
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFileFailed(Path file, IOException exception) {
                warnings.add("An unreadable file or directory was skipped.");
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult postVisitDirectory(Path directory, IOException exception) {
                if (exception != null) {
                    warnings.add("An unreadable file or directory was skipped.");
                }
                return FileVisitResult.CONTINUE;
            }
        });

        files.sort(Comparator.comparing(DiscoveredSourceFile::relativePath));
        List<RepositoryDirectoryInfo> directories = directoryCounts.entrySet().stream()
                .map(entry -> new RepositoryDirectoryInfo(
                        entry.getKey(), entry.getValue().files, entry.getValue().directories))
                .sorted(Comparator.comparing(RepositoryDirectoryInfo::path))
                .toList();
        String sourcePath = workspace.relativize(root).toString().replace('\\', '/');
        return new FileDiscoveryResult(sourcePath.isEmpty() ? "." : sourcePath,
                files, directories, warnings.stream().distinct().toList());
    }

    private String relative(Path root, Path path) {
        String relative = root.relativize(path).toString().replace('\\', '/');
        return relative.isEmpty() ? "." : relative;
    }

    private String relativeParent(String relative) {
        int separator = relative.lastIndexOf('/');
        return separator < 0 ? "." : relative.substring(0, separator);
    }

    private static final class DirectoryCounts {
        private int files;
        private int directories;
    }
}
