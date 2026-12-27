package com.repobrain.analysis.language;

import com.repobrain.analysis.model.RepositoryLanguage;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;

@Component
public class LanguageDetector {

    private static final Map<String, RepositoryLanguage> LANGUAGES = Map.ofEntries(
            Map.entry("java", RepositoryLanguage.JAVA),
            Map.entry("kt", RepositoryLanguage.KOTLIN), Map.entry("kts", RepositoryLanguage.KOTLIN),
            Map.entry("js", RepositoryLanguage.JAVASCRIPT), Map.entry("jsx", RepositoryLanguage.JAVASCRIPT),
            Map.entry("mjs", RepositoryLanguage.JAVASCRIPT), Map.entry("cjs", RepositoryLanguage.JAVASCRIPT),
            Map.entry("ts", RepositoryLanguage.TYPESCRIPT), Map.entry("tsx", RepositoryLanguage.TYPESCRIPT),
            Map.entry("py", RepositoryLanguage.PYTHON), Map.entry("pyw", RepositoryLanguage.PYTHON),
            Map.entry("go", RepositoryLanguage.GO), Map.entry("rs", RepositoryLanguage.RUST),
            Map.entry("c", RepositoryLanguage.C), Map.entry("h", RepositoryLanguage.C),
            Map.entry("cc", RepositoryLanguage.CPP), Map.entry("cpp", RepositoryLanguage.CPP),
            Map.entry("cxx", RepositoryLanguage.CPP), Map.entry("hpp", RepositoryLanguage.CPP),
            Map.entry("hh", RepositoryLanguage.CPP), Map.entry("cs", RepositoryLanguage.CSHARP),
            Map.entry("rb", RepositoryLanguage.RUBY), Map.entry("php", RepositoryLanguage.PHP),
            Map.entry("swift", RepositoryLanguage.SWIFT), Map.entry("html", RepositoryLanguage.HTML),
            Map.entry("htm", RepositoryLanguage.HTML), Map.entry("css", RepositoryLanguage.CSS),
            Map.entry("scss", RepositoryLanguage.CSS), Map.entry("sass", RepositoryLanguage.CSS),
            Map.entry("sql", RepositoryLanguage.SQL), Map.entry("sh", RepositoryLanguage.SHELL),
            Map.entry("bash", RepositoryLanguage.SHELL), Map.entry("zsh", RepositoryLanguage.SHELL),
            Map.entry("json", RepositoryLanguage.JSON), Map.entry("yaml", RepositoryLanguage.YAML),
            Map.entry("yml", RepositoryLanguage.YAML), Map.entry("xml", RepositoryLanguage.XML),
            Map.entry("xsd", RepositoryLanguage.XML), Map.entry("md", RepositoryLanguage.MARKDOWN),
            Map.entry("markdown", RepositoryLanguage.MARKDOWN));

    public RepositoryLanguage detect(Path path) {
        if (path == null || path.getFileName() == null) {
            return RepositoryLanguage.UNKNOWN;
        }
        String fileName = path.getFileName().toString();
        int extensionSeparator = fileName.lastIndexOf('.');
        if (extensionSeparator <= 0 || extensionSeparator == fileName.length() - 1) {
            return RepositoryLanguage.UNKNOWN;
        }
        return LANGUAGES.getOrDefault(fileName.substring(extensionSeparator + 1).toLowerCase(Locale.ROOT),
                RepositoryLanguage.UNKNOWN);
    }
}
