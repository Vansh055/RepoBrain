package com.repobrain.analysis.service;

import com.repobrain.analysis.discovery.FileDiscoveryResult;
import com.repobrain.analysis.discovery.RepositoryFileDiscovery;
import com.repobrain.analysis.java.JavaSourceAnalyzer;
import com.repobrain.analysis.language.LanguageDetector;
import com.repobrain.analysis.model.JavaFileAnalysis;
import com.repobrain.analysis.model.RepositoryAnalysisResult;
import com.repobrain.analysis.model.RepositoryFileAnalysis;
import com.repobrain.analysis.model.RepositoryLanguage;
import com.repobrain.analysis.processing.ProcessedSourceFile;
import com.repobrain.analysis.processing.SourceFileProcessor;
import com.repobrain.analysis.processing.SourceProcessingResult;
import com.repobrain.service.RepositoryService;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.UUID;

@Service
public class RepositoryAnalysisService {

    private final RepositoryService repositoryService;
    private final RepositoryFileDiscovery discovery;
    private final SourceFileProcessor sourceProcessor;
    private final JavaSourceAnalyzer javaAnalyzer;
    private final LanguageDetector languageDetector;
    private final AnalysisResultStore resultStore;

    public RepositoryAnalysisService(
            RepositoryService repositoryService,
            RepositoryFileDiscovery discovery,
            SourceFileProcessor sourceProcessor,
            JavaSourceAnalyzer javaAnalyzer,
            LanguageDetector languageDetector,
            AnalysisResultStore resultStore) {
        this.repositoryService = repositoryService;
        this.discovery = discovery;
        this.sourceProcessor = sourceProcessor;
        this.javaAnalyzer = javaAnalyzer;
        this.languageDetector = languageDetector;
        this.resultStore = resultStore;
    }

    public RepositoryAnalysisResult analyze(UUID repositoryId, String sourcePath) {
        repositoryService.get(repositoryId);
        FileDiscoveryResult discovered = discovery.discover(sourcePath);
        SourceProcessingResult processed = sourceProcessor.process(discovered.files());

        EnumMap<RepositoryLanguage, Integer> languageCounts = new EnumMap<>(RepositoryLanguage.class);
        discovered.files().forEach(file -> languageCounts.merge(
                languageDetector.detect(file.sourcePath()), 1, Integer::sum));
        List<String> warnings = new ArrayList<>(discovered.warnings());
        warnings.addAll(processed.warnings());

        List<RepositoryFileAnalysis> files = processed.files().stream().map(file -> mapFile(file, warnings)).toList();
        int analyzedFileCount = (int) files.stream().filter(RepositoryFileAnalysis::processed).count();
        RepositoryAnalysisResult result = new RepositoryAnalysisResult(
                UUID.randomUUID(), repositoryId, Instant.now(), discovered.sourcePath(),
                discovered.directories().size(), discovered.files().size(), analyzedFileCount,
                processed.totalBytesRead(), languageCounts, discovered.directories(), files,
                warnings.stream().distinct().toList());
        resultStore.put(result);
        return result;
    }

    public RepositoryAnalysisResult get(UUID analysisId) {
        return resultStore.get(analysisId);
    }

    private RepositoryFileAnalysis mapFile(ProcessedSourceFile file, List<String> warnings) {
        JavaFileAnalysis javaAnalysis = null;
        String diagnostic = file.diagnostic();
        if (file.processed() && file.language() == RepositoryLanguage.JAVA) {
            javaAnalysis = javaAnalyzer.analyze(file.sourceText());
            if (!javaAnalysis.parsed()) {
                diagnostic = javaAnalysis.diagnostic();
                warnings.add("Java parsing failed for " + file.path() + ".");
            }
        }
        return new RepositoryFileAnalysis(file.path(), file.language(), file.sizeBytes(),
                file.sha256(), file.processed(), diagnostic, javaAnalysis);
    }
}
