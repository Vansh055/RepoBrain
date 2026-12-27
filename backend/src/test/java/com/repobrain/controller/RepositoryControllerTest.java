package com.repobrain.controller;

import com.repobrain.dto.CreateRepositoryRequest;
import com.repobrain.dto.RepositoryResponse;
import com.repobrain.entity.RepositoryProvider;
import com.repobrain.entity.RepositoryVisibility;
import com.repobrain.exception.DuplicateRepositoryException;
import com.repobrain.exception.GlobalExceptionHandler;
import com.repobrain.exception.RepositoryNotFoundException;
import com.repobrain.github.dto.ImportGitHubRepositoryRequest;
import com.repobrain.github.exception.GitHubRateLimitException;
import com.repobrain.github.exception.GitHubPrivateRepositoryUnsupportedException;
import com.repobrain.github.exception.GitHubRepositoryUnavailableException;
import com.repobrain.github.exception.GitHubUnavailableException;
import com.repobrain.github.url.InvalidGitHubRepositoryUrlException;
import com.repobrain.github.service.GitHubRepositoryIntegrationService;
import com.repobrain.service.RepositoryService;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class RepositoryControllerTest {

    private static final UUID REPOSITORY_ID = UUID.fromString("ad7619b1-85ca-41c0-8f85-78bca9950579");
    private static final LocalValidatorFactoryBean VALIDATOR = createValidator();

    private final RepositoryService repositoryService = mock(RepositoryService.class);
    private final GitHubRepositoryIntegrationService gitHubRepositoryIntegrationService =
            mock(GitHubRepositoryIntegrationService.class);
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(
                        new RepositoryController(repositoryService, gitHubRepositoryIntegrationService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(VALIDATOR)
                .build();
    }

    @AfterAll
    static void closeValidator() {
        VALIDATOR.destroy();
    }

    @Test
    void createsRepositoryAndReturnsLocation() throws Exception {
        when(repositoryService.register(any(CreateRepositoryRequest.class))).thenReturn(repositoryResponse());

        mockMvc.perform(post("/api/v1/repositories")
                        .contentType("application/json")
                        .content("""
                                {"externalRepositoryId":42,"owner":"acme","name":"widget",
                                 "description":"A sample","defaultBranch":"main",
                                 "repositoryUrl":"https://github.com/acme/widget",
                                 "visibility":"PRIVATE"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(REPOSITORY_ID.toString()))
                .andExpect(jsonPath("$.fullName").value("acme/widget"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
                        .string("Location", "http://localhost/api/v1/repositories/" + REPOSITORY_ID));
    }

    @Test
    void rejectsInvalidCreateRequestWithFieldErrors() throws Exception {
        mockMvc.perform(post("/api/v1/repositories")
                        .contentType("application/json")
                        .content("""
                                {"externalRepositoryId":0,"owner":"","name":"",
                                "repositoryUrl":"ftp://invalid","visibility":null,"archived":false}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.externalRepositoryId").exists())
                .andExpect(jsonPath("$.fieldErrors.repositoryUrl").exists());
    }

    @Test
    void returnsConsistentNotFoundError() throws Exception {
        when(repositoryService.get(REPOSITORY_ID)).thenThrow(new RepositoryNotFoundException(REPOSITORY_ID));

        mockMvc.perform(get("/api/v1/repositories/" + REPOSITORY_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.path").value("/api/v1/repositories/" + REPOSITORY_ID));
    }

    @Test
    void rejectsMalformedUuid() throws Exception {
        mockMvc.perform(get("/api/v1/repositories/not-a-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid value for 'id'."));
    }

    @Test
    void returnsConflictForDuplicateRepository() throws Exception {
        when(repositoryService.register(any(CreateRepositoryRequest.class)))
                .thenThrow(new DuplicateRepositoryException());

        mockMvc.perform(post("/api/v1/repositories")
                        .contentType("application/json")
                        .content("""
                                {"externalRepositoryId":42,"owner":"acme","name":"widget",
                                "repositoryUrl":"https://github.com/acme/widget","visibility":"PRIVATE",
                                "archived":false}"""))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(
                        "A repository with the same external identity already exists."));
    }

    @Test
    void listsRepositoriesUsingPagedResponse() throws Exception {
        when(repositoryService.list(any(PageRequest.class)))
                .thenReturn(new PageImpl<>(List.of(repositoryResponse()), PageRequest.of(0, 20), 1));

        mockMvc.perform(get("/api/v1/repositories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(REPOSITORY_ID.toString()))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void deletesRepositoryAndReturnsNoContent() throws Exception {
        mockMvc.perform(delete("/api/v1/repositories/" + REPOSITORY_ID))
                .andExpect(status().isNoContent());
        org.mockito.Mockito.verify(repositoryService).delete(eq(REPOSITORY_ID));
    }

    @Test
    void importsRepositoryAndReturnsCreatedLocation() throws Exception {
        when(gitHubRepositoryIntegrationService.importRepository(any(ImportGitHubRepositoryRequest.class)))
                .thenReturn(repositoryResponse());

        mockMvc.perform(post("/api/v1/repositories/import")
                        .contentType("application/json")
                        .content("""
                                {"repositoryUrl":"https://github.com/acme/widget"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fullName").value("acme/widget"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
                        .string("Location", "http://localhost/api/v1/repositories/" + REPOSITORY_ID));
    }

    @Test
    void mapsInvalidGitHubUrlToBadRequest() throws Exception {
        when(gitHubRepositoryIntegrationService.importRepository(any(ImportGitHubRepositoryRequest.class)))
                .thenThrow(new InvalidGitHubRepositoryUrlException());

        mockMvc.perform(post("/api/v1/repositories/import")
                        .contentType("application/json")
                        .content("""
                                {"repositoryUrl":"https://github.com.attacker.test/acme/widget"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Provide an HTTPS URL for a repository hosted on github.com."));
    }

    @Test
    void mapsGitHubRateLimitTo429AndRetryAfterHeader() throws Exception {
        when(gitHubRepositoryIntegrationService.synchronize(REPOSITORY_ID))
                .thenThrow(new GitHubRateLimitException(403, Duration.ofSeconds(42)));

        mockMvc.perform(post("/api/v1/repositories/" + REPOSITORY_ID + "/sync"))
                .andExpect(status().isTooManyRequests())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
                        .string("Retry-After", "42"))
                .andExpect(jsonPath("$.message").value("GitHub API rate limit exceeded. Please retry later."));
    }

    @Test
    void mapsGitHubUnavailableToServiceUnavailable() throws Exception {
        when(gitHubRepositoryIntegrationService.synchronize(REPOSITORY_ID))
                .thenThrow(new GitHubUnavailableException());

        mockMvc.perform(post("/api/v1/repositories/" + REPOSITORY_ID + "/sync"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message").value("GitHub is temporarily unavailable. Please retry later."));
    }

    @Test
    void mapsMissingRemoteRepositoryToNotFound() throws Exception {
        when(gitHubRepositoryIntegrationService.synchronize(REPOSITORY_ID))
                .thenThrow(new GitHubRepositoryUnavailableException());

        mockMvc.perform(post("/api/v1/repositories/" + REPOSITORY_ID + "/sync"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message")
                        .value("GitHub repository or pull request was not found or is unavailable."));
    }

    @Test
    void rejectsPrivateRepositoryWithUnprocessableEntity() throws Exception {
        when(gitHubRepositoryIntegrationService.importRepository(any(ImportGitHubRepositoryRequest.class)))
                .thenThrow(new GitHubPrivateRepositoryUnsupportedException());

        mockMvc.perform(post("/api/v1/repositories/import")
                        .contentType("application/json")
                        .content("""
                                {"repositoryUrl":"https://github.com/acme/private-widget"}
                                """))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("Only public GitHub repositories are supported."));
    }

    private RepositoryResponse repositoryResponse() {
        Instant timestamp = Instant.parse("2026-01-01T00:00:00Z");
        return new RepositoryResponse(REPOSITORY_ID, RepositoryProvider.GITHUB, "github.com", 42L,
                "acme", "widget", "acme/widget", "A sample", "main",
                "https://github.com/acme/widget", RepositoryVisibility.PRIVATE, false, timestamp, timestamp);
    }

    private static LocalValidatorFactoryBean createValidator() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        return validator;
    }
}
