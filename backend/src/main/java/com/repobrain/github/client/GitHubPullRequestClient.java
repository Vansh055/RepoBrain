package com.repobrain.github.client;

import com.repobrain.github.dto.GitHubPullRequestCommitResponse;
import com.repobrain.github.dto.GitHubPullRequestFileResponse;
import com.repobrain.github.dto.GitHubPullRequestResponse;
import com.repobrain.github.exception.GitHubApiException;
import com.repobrain.github.exception.GitHubRateLimitException;
import com.repobrain.github.exception.GitHubRepositoryUnavailableException;
import com.repobrain.github.exception.GitHubUnavailableException;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Component
public class GitHubPullRequestClient {

    private final RestClient restClient;

    public GitHubPullRequestClient(RestClient gitHubRestClient) {
        this.restClient = gitHubRestClient;
    }

    public List<GitHubPullRequestResponse> listPullRequests(
            String owner, String repository, int page, int perPage) {
        return getList("/repos/{owner}/{repository}/pulls?state=all&per_page={perPage}&page={page}",
                new ParameterizedTypeReference<>() { }, owner, repository, perPage, page);
    }

    public GitHubPullRequestResponse getPullRequest(String owner, String repository, int number) {
        try {
            return response("/repos/{owner}/{repository}/pulls/{number}", owner, repository, number)
                    .body(GitHubPullRequestResponse.class);
        } catch (ResourceAccessException exception) {
            throw new GitHubUnavailableException();
        }
    }

    public List<GitHubPullRequestFileResponse> listChangedFiles(
            String owner, String repository, int number, int page, int perPage) {
        return getList("/repos/{owner}/{repository}/pulls/{number}/files?per_page={perPage}&page={page}",
                new ParameterizedTypeReference<>() { }, owner, repository, number, perPage, page);
    }

    public List<GitHubPullRequestCommitResponse> listCommits(
            String owner, String repository, int number, int page, int perPage) {
        return getList("/repos/{owner}/{repository}/pulls/{number}/commits?per_page={perPage}&page={page}",
                new ParameterizedTypeReference<>() { }, owner, repository, number, perPage, page);
    }

    private <T> List<T> getList(String path, ParameterizedTypeReference<List<T>> type, Object... variables) {
        try {
            List<T> body = response(path, variables).body(type);
            return body == null ? List.of() : List.copyOf(body);
        } catch (ResourceAccessException exception) {
            throw new GitHubUnavailableException();
        }
    }

    private RestClient.ResponseSpec response(String path, Object... variables) {
        return restClient.get().uri(path, variables).retrieve()
                .onStatus(status -> !status.is2xxSuccessful(), (request, response) -> {
                    int status = response.getStatusCode().value();
                    if (status == 404) {
                        throw new GitHubRepositoryUnavailableException();
                    }
                    if (status == 429 || (status == 403 && ("0".equals(
                            response.getHeaders().getFirst("X-RateLimit-Remaining"))
                            || response.getHeaders().containsHeader("Retry-After")))) {
                        throw new GitHubRateLimitException(status, retryAfter(response));
                    }
                    if (status >= 500) {
                        throw new GitHubUnavailableException();
                    }
                    throw new GitHubApiException(status);
                });
    }

    private Duration retryAfter(org.springframework.http.client.ClientHttpResponse response) {
        Optional<Duration> retryAfterHeader = Optional.ofNullable(response.getHeaders().getFirst("Retry-After"))
                .flatMap(this::parseRetryAfter);
        if (retryAfterHeader.isPresent()) {
            return retryAfterHeader.get();
        }
        return Optional.ofNullable(response.getHeaders().getFirst("X-RateLimit-Reset"))
                .flatMap(this::parseReset)
                .orElse(Duration.ZERO);
    }

    private Optional<Duration> parseRetryAfter(String value) {
        try {
            return Optional.of(Duration.ofSeconds(Math.max(0, Long.parseLong(value))));
        } catch (NumberFormatException exception) {
            return Optional.empty();
        }
    }

    private Optional<Duration> parseReset(String value) {
        try {
            long resetAt = Long.parseLong(value);
            return Optional.of(Duration.between(Instant.now(), Instant.ofEpochSecond(resetAt)).isNegative()
                    ? Duration.ZERO : Duration.between(Instant.now(), Instant.ofEpochSecond(resetAt)));
        } catch (NumberFormatException | java.time.DateTimeException exception) {
            return Optional.empty();
        }
    }
}
