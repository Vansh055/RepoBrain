package com.repobrain.analysis.filter;

import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;

@Component
public class RepositoryFileFilter {

    private static final Set<String> IGNORED_DIRECTORIES = Set.of(
            ".git", ".hg", ".svn", ".idea", ".vscode", ".gradle", ".next", ".nuxt",
            "node_modules", "vendor", "target", "build", "out", "dist", "coverage",
            "__pycache__", "site-packages", "venv", ".venv", "bower_components", "pods",
            "carthage", "deriveddata", "generated", "generated-sources", "generated-test-sources");

    private static final Set<String> IGNORED_FILES = Set.of(
            "package-lock.json", "npm-shrinkwrap.json", "yarn.lock", "pnpm-lock.yaml",
            "composer.lock", "cargo.lock", "poetry.lock", "pipfile.lock", "gemfile.lock", "go.sum");

    private static final Set<String> BINARY_EXTENSIONS = Set.of(
            "class", "jar", "war", "ear", "zip", "gz", "tgz", "7z", "rar", "exe", "dll", "so",
            "dylib", "bin", "dat", "pdf", "png", "jpg", "jpeg", "gif", "webp", "ico", "bmp", "tif",
            "tiff", "mp3", "wav", "ogg", "mp4", "mov", "avi", "woff", "woff2", "ttf", "otf", "eot",
            "sqlite", "db", "pyc", "pyo", "o", "obj", "a", "lib", "pdb", "iso");

    public boolean shouldIgnoreDirectory(String name) {
        return name != null && IGNORED_DIRECTORIES.contains(name.toLowerCase(Locale.ROOT));
    }

    public boolean shouldIgnoreFile(Path path) {
        if (path == null || path.getFileName() == null) {
            return true;
        }
        String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
        if (IGNORED_FILES.contains(name)
                || name.endsWith(".min.js")
                || name.endsWith(".min.css")
                || name.endsWith(".map")
                || name.contains(".generated.")
                || name.endsWith(".pb.java")) {
            return true;
        }
        int extensionSeparator = name.lastIndexOf('.');
        return extensionSeparator >= 0 && BINARY_EXTENSIONS.contains(name.substring(extensionSeparator + 1));
    }
}
