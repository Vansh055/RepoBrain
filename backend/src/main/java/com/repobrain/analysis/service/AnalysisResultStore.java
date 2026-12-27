package com.repobrain.analysis.service;

import com.repobrain.analysis.config.AnalysisProperties;
import com.repobrain.analysis.model.RepositoryAnalysisResult;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Component
public class AnalysisResultStore {

    private final int capacity;
    private final Map<UUID, RepositoryAnalysisResult> results = new LinkedHashMap<>(16, 0.75f, true);

    public AnalysisResultStore(AnalysisProperties properties) {
        this.capacity = properties.resultCacheCapacity();
    }

    public synchronized void put(RepositoryAnalysisResult result) {
        results.put(result.analysisId(), result);
        while (results.size() > capacity) {
            UUID eldest = results.keySet().iterator().next();
            results.remove(eldest);
        }
    }

    public synchronized RepositoryAnalysisResult get(UUID id) {
        RepositoryAnalysisResult result = results.get(id);
        if (result == null) {
            throw new RepositoryAnalysisNotFoundException(id);
        }
        return result;
    }
}
