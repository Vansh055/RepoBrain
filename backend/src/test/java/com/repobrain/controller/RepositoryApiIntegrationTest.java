package com.repobrain.controller;

import com.repobrain.analysis.discovery.InvalidAnalysisSourcePathException;
import com.repobrain.analysis.model.RepositoryAnalysisResult;
import com.repobrain.analysis.service.RepositoryAnalysisService;
import com.repobrain.entity.PullRequestState;
import com.repobrain.exception.PullRequestNotFoundException;
import com.repobrain.pullrequest.dto.PullRequestDetailResponse;
import com.repobrain.pullrequest.dto.PullRequestResponse;
import com.repobrain.pullrequest.dto.RepositoryPullRequestSyncResponse;
import com.repobrain.pullrequest.service.PullRequestService;
import com.repobrain.entity.Repository;
import com.repobrain.entity.RepositoryProvider;
import com.repobrain.repository.RepositoryJpaRepository;
import com.repobrain.repository.PullRequestJpaRepository;
import com.repobrain.repository.PullRequestChangedFileJpaRepository;
import com.repobrain.repository.PullRequestCommitJpaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "DB_URL=jdbc:postgresql://localhost:5432/test_db",
        "DB_USERNAME=test-user",
        "DB_PASSWORD=",
        "spring.autoconfigure.exclude=org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration,org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration"
})
class RepositoryApiIntegrationTest {

    @Autowired
    private WebApplicationContext applicationContext;

    private MockMvc mockMvc;

    @MockitoBean
    private RepositoryJpaRepository repository;

    @MockitoBean
    private RepositoryAnalysisService analysisService;

    @MockitoBean
    private PullRequestJpaRepository pullRequestJpaRepository;

    @MockitoBean
    private PullRequestChangedFileJpaRepository pullRequestChangedFileJpaRepository;

    @MockitoBean
    private PullRequestCommitJpaRepository pullRequestCommitJpaRepository;

    @MockitoBean
    private PullRequestService pullRequestService;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(applicationContext).build();
    }

    @Test
    void applicationRoutesAndAdviceReturnValidationErrors() throws Exception {
        mockMvc.perform(post("/api/v1/repositories")
                        .contentType("application/json")
                        .content("""
                                {"externalRepositoryId":-1,"owner":"","name":"",
                                "repositoryUrl":"ftp://invalid","visibility":null,"archived":false}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.owner").exists());
    }

    @Test
    void applicationServicePreventsDuplicateExternalRepository() throws Exception {
        when(repository.existsByProviderAndHostAndExternalRepositoryId(
                RepositoryProvider.GITHUB, Repository.GITHUB_HOST, 42L)).thenReturn(true);

        mockMvc.perform(post("/api/v1/repositories")
                        .contentType("application/json")
                        .content("""
                                {"externalRepositoryId":42,"owner":"acme","name":"widget",
                                "repositoryUrl":"https://github.com/acme/widget","visibility":"PRIVATE",
                                "archived":false}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void applicationMapsUnknownRepositoryToNotFound() throws Exception {
        when(repository.findById(any())).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/v1/repositories/00000000-0000-0000-0000-000000000001"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Not Found"));
    }

    @Test
    void applicationCanStartAndRetrieveRepositoryAnalysis() throws Exception {
        UUID repositoryId = UUID.randomUUID();
        UUID analysisId = UUID.randomUUID();
        RepositoryAnalysisResult result = new RepositoryAnalysisResult(analysisId, repositoryId, Instant.now(),
                "checkout", 1, 0, 0, 0, Map.of(), List.of(), List.of(), List.of());
        when(analysisService.analyze(eq(repositoryId), eq("checkout"))).thenReturn(result);
        when(analysisService.get(analysisId)).thenReturn(result);

        mockMvc.perform(post("/api/v1/repositories/{id}/analysis", repositoryId)
                        .contentType("application/json")
                        .content("{\"sourcePath\":\"checkout\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.analysisId").value(analysisId.toString()))
                .andExpect(jsonPath("$.repositoryId").value(repositoryId.toString()))
                .andExpect(jsonPath("$.sourcePath").value("checkout"));

        mockMvc.perform(get("/api/v1/repository-analyses/{id}", analysisId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.analysisId").value(analysisId.toString()));
    }

    @Test
    void applicationValidatesAnalysisRequestsAndReportsUnsafePaths() throws Exception {
        UUID repositoryId = UUID.randomUUID();
        mockMvc.perform(post("/api/v1/repositories/{id}/analysis", repositoryId)
                        .contentType("application/json")
                        .content("{\"sourcePath\":\" \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.sourcePath").exists());

        doThrow(new InvalidAnalysisSourcePathException())
                .when(analysisService).analyze(eq(repositoryId), eq("../outside"));
        mockMvc.perform(post("/api/v1/repositories/{id}/analysis", repositoryId)
                        .contentType("application/json")
                        .content("{\"sourcePath\":\"../outside\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void applicationExposesPullRequestListingImportAndSynchronizationRoutes() throws Exception {
        UUID repositoryId = UUID.randomUUID();
        UUID pullRequestId = UUID.randomUUID();
        PullRequestResponse pullRequest = pullRequestResponse(pullRequestId, repositoryId);
        PullRequestDetailResponse detail = new PullRequestDetailResponse(pullRequest, List.of(), List.of());
        when(pullRequestService.list(eq(repositoryId), eq(PullRequestState.OPEN), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(pullRequest)));
        when(pullRequestService.importPullRequest(repositoryId, 42)).thenReturn(detail);
        when(pullRequestService.get(pullRequestId)).thenReturn(detail);
        when(pullRequestService.synchronize(pullRequestId)).thenReturn(detail);
        when(pullRequestService.synchronizeRepository(repositoryId))
                .thenReturn(new RepositoryPullRequestSyncResponse(repositoryId, 1, false));

        mockMvc.perform(get("/api/v1/repositories/{id}/pull-requests?state=OPEN", repositoryId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].number").value(42));
        mockMvc.perform(post("/api/v1/repositories/{id}/pull-requests/import", repositoryId)
                        .contentType("application/json").content("{\"number\":42}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.pullRequest.number").value(42));
        mockMvc.perform(post("/api/v1/repositories/{id}/pull-requests/sync", repositoryId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.syncedCount").value(1));
        mockMvc.perform(get("/api/v1/pull-requests/{id}", pullRequestId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pullRequest.id").value(pullRequestId.toString()));
        mockMvc.perform(post("/api/v1/pull-requests/{id}/sync", pullRequestId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pullRequest.state").value("OPEN"));
    }

    @Test
    void applicationValidatesPullRequestImportAndMapsMissingPullRequestToNotFound() throws Exception {
        UUID repositoryId = UUID.randomUUID();
        UUID pullRequestId = UUID.randomUUID();
        mockMvc.perform(post("/api/v1/repositories/{id}/pull-requests/import", repositoryId)
                        .contentType("application/json").content("{\"number\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.number").exists());
        when(pullRequestService.get(pullRequestId)).thenThrow(new PullRequestNotFoundException(pullRequestId));
        mockMvc.perform(get("/api/v1/pull-requests/{id}", pullRequestId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    private PullRequestResponse pullRequestResponse(UUID id, UUID repositoryId) {
        Instant now = Instant.parse("2025-01-02T03:04:05Z");
        return new PullRequestResponse(id, repositoryId, 9001, 42, PullRequestState.OPEN, false,
                "Add widget", "Body", "dev-user", "main", "feature", "head-sha", now, now,
                null, null, false, false, now, now);
    }
}
