package com.repobrain.github.client;

import com.repobrain.github.config.GitHubClientConfiguration;
import com.repobrain.github.config.GitHubClientProperties;
import com.repobrain.github.exception.GitHubRateLimitException;
import com.repobrain.github.exception.GitHubRepositoryUnavailableException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class GitHubPullRequestClientTest {

    private MockRestServiceServer server;
    private GitHubPullRequestClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = new GitHubClientConfiguration().gitHubRestClientBuilder(
                new GitHubClientProperties(null, null, null));
        server = MockRestServiceServer.bindTo(builder).build();
        client = new GitHubPullRequestClient(builder.build());
    }

    @Test
    void listsPullRequestsWithExplicitPaginationAndMapsMetadata() {
        server.expect(requestTo("https://api.github.com/repos/acme/widget/pulls?state=all&per_page=100&page=2"))
                .andExpect(method(org.springframework.http.HttpMethod.GET))
                .andRespond(withSuccess("""
                        [{"id":9001,"number":42,"state":"open","draft":true,"title":"Add widget",
                          "body":"Description","user":{"login":"dev-user"},
                          "base":{"ref":"main","sha":"aaa"},
                          "head":{"ref":"feature/widget","sha":"bbb"},
                          "created_at":"2025-01-02T03:04:05Z","updated_at":"2025-01-02T04:04:05Z",
                          "closed_at":null,"merged_at":null,"html_url":"https://github.com/acme/widget/pull/42"}]
                        """, MediaType.APPLICATION_JSON));

        var pullRequests = client.listPullRequests("acme", "widget", 2, 100);

        assertThat(pullRequests).hasSize(1);
        assertThat(pullRequests.getFirst().id()).isEqualTo(9001);
        assertThat(pullRequests.getFirst().base().ref()).isEqualTo("main");
        assertThat(pullRequests.getFirst().head().sha()).isEqualTo("bbb");
        assertThat(pullRequests.getFirst().updatedAt().toString()).isEqualTo("2025-01-02T04:04:05Z");
        server.verify();
    }

    @Test
    void retrievesPullRequestFilesAndCommitMetadata() {
        server.expect(requestTo("https://api.github.com/repos/acme/widget/pulls/42/files?per_page=100&page=1"))
                .andRespond(withSuccess("""
                        [{"sha":"blob1","filename":"src/App.java","status":"modified","additions":2,
                          "deletions":1,"changes":3,"patch":"@@ -1 +1 @@","previous_filename":null}]
                        """, MediaType.APPLICATION_JSON));
        server.expect(requestTo("https://api.github.com/repos/acme/widget/pulls/42/commits?per_page=100&page=1"))
                .andRespond(withSuccess("""
                        [{"sha":"commit1","author":{"login":"dev-user"},
                          "commit":{"message":"Update widget","author":{"name":"Dev","email":"dev@example.test",
                          "date":"2025-01-02T03:04:05Z"}},
                          "html_url":"https://github.com/acme/widget/commit/commit1"}]
                        """, MediaType.APPLICATION_JSON));

        var files = client.listChangedFiles("acme", "widget", 42, 1, 100);
        var commits = client.listCommits("acme", "widget", 42, 1, 100);

        assertThat(files.getFirst().filename()).isEqualTo("src/App.java");
        assertThat(files.getFirst().patch()).isEqualTo("@@ -1 +1 @@");
        assertThat(commits.getFirst().sha()).isEqualTo("commit1");
        assertThat(commits.getFirst().commit().message()).isEqualTo("Update widget");
        server.verify();
    }

    @Test
    void mapsMissingPullRequestAndRateLimitToExistingSafeExceptions() {
        server.expect(requestTo("https://api.github.com/repos/acme/widget/pulls/999"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));
        server.expect(requestTo("https://api.github.com/repos/acme/widget/pulls/42/files?per_page=100&page=1"))
                .andRespond(withStatus(HttpStatus.FORBIDDEN).header("X-RateLimit-Remaining", "0"));

        assertThatThrownBy(() -> client.getPullRequest("acme", "widget", 999))
                .isInstanceOf(GitHubRepositoryUnavailableException.class);
        assertThatThrownBy(() -> client.listChangedFiles("acme", "widget", 42, 1, 100))
                .isInstanceOf(GitHubRateLimitException.class);
        server.verify();
    }
}
