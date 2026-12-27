package com.repobrain.github.service;

import com.repobrain.dto.CreateRepositoryRequest;
import com.repobrain.dto.RepositoryResponse;
import com.repobrain.dto.UpdateRepositoryRequest;
import com.repobrain.entity.RepositoryProvider;
import com.repobrain.entity.RepositoryVisibility;
import com.repobrain.github.client.GitHubRepositoryClient;
import com.repobrain.github.dto.GitHubOwnerResponse;
import com.repobrain.github.dto.GitHubRepositoryResponse;
import com.repobrain.github.dto.ImportGitHubRepositoryRequest;
import com.repobrain.service.RepositoryService;
import com.repobrain.github.url.GitHubRepositoryUrlParser;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GitHubRepositoryIntegrationServiceTest {

    private static final UUID INTERNAL_ID = UUID.fromString("6e68fcd0-07e2-4ca6-a722-89ec23e3b523");

    private final GitHubRepositoryClient gitHubClient = mock(GitHubRepositoryClient.class);
    private final RepositoryService repositoryService = mock(RepositoryService.class);
    private final GitHubRepositoryMapper mapper = new GitHubRepositoryMapper(new GitHubRepositoryUrlParser());
    private final GitHubRepositoryIntegrationService integrationService = new GitHubRepositoryIntegrationService(
            gitHubClient, new GitHubRepositoryUrlParser(), mapper, repositoryService);

    @Test
    void importsPublicRepositoryFromValidatedGitHubUrl() {
        when(gitHubClient.getRepository("acme", "widget")).thenReturn(remote("acme", "widget", "Example"));
        when(repositoryService.register(any(CreateRepositoryRequest.class))).thenReturn(repositoryResponse("widget"));

        RepositoryResponse result = integrationService.importRepository(
                new ImportGitHubRepositoryRequest("https://github.com/acme/widget.git"));

        assertThat(result.fullName()).isEqualTo("acme/widget");
        verify(repositoryService).register(eq(new CreateRepositoryRequest(
                987L, "acme", "widget", "Example", "main", "https://github.com/acme/widget",
                RepositoryVisibility.PUBLIC, false)));
    }

    @Test
    void synchronizesUsingStableGitHubIdAndUpdatesRenamedMetadata() {
        when(repositoryService.get(INTERNAL_ID)).thenReturn(repositoryResponse("widget"));
        when(gitHubClient.getRepositoryById(987L)).thenReturn(remote("acme-renamed", "widget-v2", "Updated"));
        when(repositoryService.update(eq(INTERNAL_ID), any(UpdateRepositoryRequest.class)))
                .thenReturn(repositoryResponse("widget-v2"));

        RepositoryResponse result = integrationService.synchronize(INTERNAL_ID);

        assertThat(result.name()).isEqualTo("widget-v2");
        verify(gitHubClient).getRepositoryById(987L);
        verify(repositoryService).update(eq(INTERNAL_ID), eq(new UpdateRepositoryRequest(
                "acme-renamed", "widget-v2", "Updated", "main", "https://github.com/acme-renamed/widget-v2",
                RepositoryVisibility.PUBLIC, false)));
    }

    @Test
    void rejectsUnexpectedExternalIdentityDuringSynchronization() {
        when(repositoryService.get(INTERNAL_ID)).thenReturn(repositoryResponse("widget"));
        when(gitHubClient.getRepositoryById(987L)).thenReturn(remoteWithId(988, "acme", "widget"));

        assertThatThrownBy(() -> integrationService.synchronize(INTERNAL_ID))
                .isInstanceOf(com.repobrain.github.exception.GitHubApiException.class)
                .hasMessage("GitHub returned a different repository identity.");
    }

    private GitHubRepositoryResponse remote(String owner, String name, String description) {
        return new GitHubRepositoryResponse(987, name, owner + "/" + name, new GitHubOwnerResponse(owner),
                description, "main", "https://github.com/" + owner + "/" + name, false, "public", false);
    }

    private GitHubRepositoryResponse remoteWithId(long id, String owner, String name) {
        return new GitHubRepositoryResponse(id, name, owner + "/" + name, new GitHubOwnerResponse(owner),
                null, "main", "https://github.com/" + owner + "/" + name, false, "public", false);
    }

    private RepositoryResponse repositoryResponse(String name) {
        Instant timestamp = Instant.parse("2026-01-01T00:00:00Z");
        return new RepositoryResponse(INTERNAL_ID, RepositoryProvider.GITHUB, "github.com", 987L,
                "acme", name, "acme/" + name, null, "main", "https://github.com/acme/" + name,
                RepositoryVisibility.PUBLIC, false, timestamp, timestamp);
    }
}
