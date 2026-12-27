package com.repobrain.analysis.controller;

import com.repobrain.analysis.dto.AnalyzeRepositoryRequest;
import com.repobrain.analysis.model.RepositoryAnalysisResult;
import com.repobrain.analysis.service.RepositoryAnalysisService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class RepositoryAnalysisController {

    private final RepositoryAnalysisService analysisService;

    public RepositoryAnalysisController(RepositoryAnalysisService analysisService) {
        this.analysisService = analysisService;
    }

    @PostMapping("/repositories/{repositoryId}/analysis")
    public ResponseEntity<RepositoryAnalysisResult> analyze(
            @PathVariable UUID repositoryId,
            @Valid @RequestBody AnalyzeRepositoryRequest request) {
        RepositoryAnalysisResult result = analysisService.analyze(repositoryId, request.sourcePath());
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/v1/repository-analyses/{analysisId}")
                .buildAndExpand(result.analysisId())
                .toUri();
        return ResponseEntity.created(location).body(result);
    }

    @GetMapping("/repository-analyses/{analysisId}")
    public ResponseEntity<RepositoryAnalysisResult> get(@PathVariable UUID analysisId) {
        return ResponseEntity.ok(analysisService.get(analysisId));
    }
}
