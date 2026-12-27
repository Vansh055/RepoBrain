package com.repobrain.github.client;

import com.repobrain.github.dto.GitHubRepositoryResponse;
import com.repobrain.github.config.GitHubClientConfiguration;
import com.repobrain.github.config.GitHubClientProperties;
import com.repobrain.github.exception.GitHubRateLimitException;
import com.repobrain.github.exception.GitHubRepositoryUnavailableException;
import com.repobrain.github.exception.GitHubUnavailableException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class GitHubRepositoryClientTest {

    private MockRestServiceServer server;
    private GitHubRepositoryClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = new GitHubClientConfiguration().gitHubRestClientBuilder(
                new GitHubClientProperties(null, null, null));
        server = MockRestServiceServer.bindTo(builder).build();
        client = new GitHubRepositoryClient(builder.build());
    }

    @Test
    void loadsAndMapsGitHubRepositoryMetadata() {
        server.expect(requestTo("https://api.github.com/repos/acme/widget"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(HttpHeaders.ACCEPT, "application/vnd.github+json"))
                .andExpect(header("X-GitHub-Api-Version", "2022-11-28"))
                .andExpect(header(HttpHeaders.USER_AGENT, "RepoBrain"))
                .andRespond(withSuccess("""
                        {"id":987,"name":"widget","full_name":"acme/widget",
                         "owner":{"login":"acme"},"description":"Example",
                         "default_branch":"main","html_url":"https://github.com/acme/widget",
                         "private":false,"visibility":"public","archived":false}
                        """, MediaType.APPLICATION_JSON));

        GitHubRepositoryResponse response = client.getRepository("acme", "widget");

        assertThat(response.id()).isEqualTo(987);
        assertThat(response.owner().login()).isEqualTo("acme");
        assertThat(response.defaultBranch()).isEqualTo("main");
        assertThat(response.privateRepository()).isFalse();
        server.verify();
    }

    @Test
    void addsBearerAuthorizationOnlyWhenTokenIsConfigured() {
        RestClient.Builder builder = new GitHubClientConfiguration().gitHubRestClientBuilder(
                new GitHubClientProperties("test-token", null, null));
        MockRestServiceServer tokenServer = MockRestServiceServer.bindTo(builder).build();
        GitHubRepositoryClient authenticatedClient = new GitHubRepositoryClient(builder.build());
        tokenServer.expect(requestTo("https://api.github.com/repositories/987"))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer test-token"))
                .andRespond(withSuccess("""
                        {"id":987,"name":"widget","full_name":"acme/widget",
                         "owner":{"login":"acme"},"html_url":"https://github.com/acme/widget",
                         "private":false,"visibility":"public","archived":false}
                        """, MediaType.APPLICATION_JSON));

        assertThat(authenticatedClient.getRepositoryById(987).id()).isEqualTo(987);
        tokenServer.verify();
    }

    @Test
    void looksUpRepositoryByStableGitHubIdForSynchronization() {
        server.expect(requestTo("https://api.github.com/repositories/987"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        {"id":987,"name":"renamed","full_name":"acme/renamed",
                         "owner":{"login":"acme"},"html_url":"https://github.com/acme/renamed",
                         "private":false,"visibility":"public","archived":false}
                        """, MediaType.APPLICATION_JSON));

        assertThat(client.getRepositoryById(987).fullName()).isEqualTo("acme/renamed");
        server.verify();
    }

    @Test
    void mapsMissingRepositoryToUnavailableException() {
        server.expect(requestTo("https://api.github.com/repos/acme/missing"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertThatThrownBy(() -> client.getRepository("acme", "missing"))
                .isInstanceOf(GitHubRepositoryUnavailableException.class);
        server.verify();
    }

    @Test
    void mapsRateLimitAndRetryAfterWithoutReturningGitHubBody() {
        server.expect(requestTo("https://api.github.com/repos/acme/widget"))
                .andRespond(withStatus(HttpStatus.FORBIDDEN)
                        .header("X-RateLimit-Remaining", "0")
                        .header("Retry-After", "42")
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"message\":\"private details\"}"));

        assertThatThrownBy(() -> client.getRepository("acme", "widget"))
                .isInstanceOfSatisfying(GitHubRateLimitException.class, exception ->
                        assertThat(exception.getRetryAfter().toSeconds()).isEqualTo(42));
        server.verify();
    }

    @Test
    void recognizesSecondaryRateLimitFromRetryAfterHeader() {
        server.expect(requestTo("https://api.github.com/repos/acme/widget"))
                .andRespond(withStatus(HttpStatus.FORBIDDEN).header("Retry-After", "7"));

        assertThatThrownBy(() -> client.getRepository("acme", "widget"))
                .isInstanceOfSatisfying(GitHubRateLimitException.class, exception ->
                        assertThat(exception.getRetryAfter().toSeconds()).isEqualTo(7));
        server.verify();
    }

    @Test
    void mapsTransportFailureToSafeUnavailableException() {
        server.expect(requestTo("https://api.github.com/repos/acme/widget"))
                .andRespond(request -> {
                    throw new org.springframework.web.client.ResourceAccessException("network detail");
                });

        assertThatThrownBy(() -> client.getRepository("acme", "widget"))
                .isInstanceOf(GitHubUnavailableException.class)
                .hasMessage("GitHub is temporarily unavailable. Please retry later.");
        server.verify();
    }
}
