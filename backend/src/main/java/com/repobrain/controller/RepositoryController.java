package com.repobrain.controller;

import com.repobrain.dto.CreateRepositoryRequest;
import com.repobrain.dto.RepositoryResponse;
import com.repobrain.dto.UpdateRepositoryRequest;
import com.repobrain.github.dto.ImportGitHubRepositoryRequest;
import com.repobrain.github.service.GitHubRepositoryIntegrationService;
import com.repobrain.service.RepositoryService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/v1/repositories")
public class RepositoryController {

    private final RepositoryService repositoryService;
    private final GitHubRepositoryIntegrationService gitHubRepositoryIntegrationService;

    public RepositoryController(
            RepositoryService repositoryService,
            GitHubRepositoryIntegrationService gitHubRepositoryIntegrationService) {
        this.repositoryService = repositoryService;
        this.gitHubRepositoryIntegrationService = gitHubRepositoryIntegrationService;
    }

    @PostMapping("/import")
    public ResponseEntity<RepositoryResponse> importFromGitHub(
            @Valid @RequestBody ImportGitHubRepositoryRequest request) {
        RepositoryResponse response = gitHubRepositoryIntegrationService.importRepository(request);
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/v1/repositories/{id}")
                .buildAndExpand(response.id())
                .toUri();
        return ResponseEntity.created(location).body(response);
    }

    @PostMapping("/{id}/sync")
    public ResponseEntity<RepositoryResponse> synchronize(@PathVariable UUID id) {
        return ResponseEntity.ok(gitHubRepositoryIntegrationService.synchronize(id));
    }

    @PostMapping
    public ResponseEntity<RepositoryResponse> register(@Valid @RequestBody CreateRepositoryRequest request) {
        RepositoryResponse response = repositoryService.register(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(response.id())
                .toUri();
        return ResponseEntity.created(location).body(response);
    }

    @GetMapping
    public ResponseEntity<?> list(
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "Page must be zero or greater") int page,
            @RequestParam(defaultValue = "20") @Min(value = 1, message = "Size must be at least 1")
            @Max(value = 100, message = "Size must not exceed 100") int size) {
        return ResponseEntity.ok(repositoryService.list(
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "updatedAt"))));
    }

    @GetMapping("/{id}")
    public ResponseEntity<RepositoryResponse> get(@PathVariable UUID id) {
        return ResponseEntity.ok(repositoryService.get(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<RepositoryResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateRepositoryRequest request) {
        return ResponseEntity.ok(repositoryService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        repositoryService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
