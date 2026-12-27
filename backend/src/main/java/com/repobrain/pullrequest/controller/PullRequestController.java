package com.repobrain.pullrequest.controller;

import com.repobrain.entity.PullRequestState;
import com.repobrain.pullrequest.dto.ImportPullRequestRequest;
import com.repobrain.pullrequest.dto.PullRequestDetailResponse;
import com.repobrain.pullrequest.dto.PullRequestPageResponse;
import com.repobrain.pullrequest.dto.RepositoryPullRequestSyncResponse;
import com.repobrain.pullrequest.service.PullRequestService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/v1")
public class PullRequestController {

    private final PullRequestService pullRequestService;

    public PullRequestController(PullRequestService pullRequestService) {
        this.pullRequestService = pullRequestService;
    }

    @GetMapping("/repositories/{repositoryId}/pull-requests")
    public ResponseEntity<PullRequestPageResponse> list(
            @PathVariable UUID repositoryId,
            @RequestParam(required = false) PullRequestState state,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "Page must be zero or greater") int page,
            @RequestParam(defaultValue = "20") @Min(value = 1, message = "Size must be at least 1")
            @Max(value = 100, message = "Size must not exceed 100") int size) {
        return ResponseEntity.ok(PullRequestPageResponse.from(pullRequestService.list(repositoryId, state,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "githubUpdatedAt")))));
    }

    @PostMapping("/repositories/{repositoryId}/pull-requests/import")
    public ResponseEntity<PullRequestDetailResponse> importPullRequest(
            @PathVariable UUID repositoryId,
            @Valid @RequestBody ImportPullRequestRequest request) {
        PullRequestDetailResponse result = pullRequestService.importPullRequest(repositoryId, request.number());
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/v1/pull-requests/{id}")
                .buildAndExpand(result.pullRequest().id())
                .toUri();
        return ResponseEntity.created(location).body(result);
    }

    @PostMapping("/repositories/{repositoryId}/pull-requests/sync")
    public ResponseEntity<RepositoryPullRequestSyncResponse> synchronizeRepository(
            @PathVariable UUID repositoryId) {
        return ResponseEntity.ok(pullRequestService.synchronizeRepository(repositoryId));
    }

    @GetMapping("/pull-requests/{id}")
    public ResponseEntity<PullRequestDetailResponse> get(@PathVariable UUID id) {
        return ResponseEntity.ok(pullRequestService.get(id));
    }

    @PostMapping("/pull-requests/{id}/sync")
    public ResponseEntity<PullRequestDetailResponse> synchronize(@PathVariable UUID id) {
        return ResponseEntity.ok(pullRequestService.synchronize(id));
    }
}
