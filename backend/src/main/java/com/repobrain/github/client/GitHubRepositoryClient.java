package com.repobrain.github.client;

import com.repobrain.github.dto.GitHubRepositoryResponse;
import com.repobrain.github.exception.GitHubApiException;
import com.repobrain.github.exception.GitHubRateLimitException;
import com.repobrain.github.exception.GitHubRepositoryUnavailableException;
import com.repobrain.github.exception.GitHubUnavailableException;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

@Component
public class GitHubRepositoryClient {

    private final RestClient restClient;

    public GitHubRepositoryClient(RestClient gitHubRestClient) {
        this.restClient = gitHubRestClient;
    }

    public GitHubRepositoryResponse getRepository(String owner, String name) {
        return get("/repos/{owner}/{name}", owner, name);
    }

    public GitHubRepositoryResponse getRepositoryById(long repositoryId) {
        return get("/repositories/{repositoryId}", repositoryId);
    }

    private GitHubRepositoryResponse get(String path, Object... uriVariables) {
        try {
            return restClient.get()
                    .uri(path, uriVariables)
                    .retrieve()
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
                    })
                    .body(GitHubRepositoryResponse.class);
        } catch (ResourceAccessException exception) {
            throw new GitHubUnavailableException();
        }
    }

    private Duration retryAfter(org.springframework.http.client.ClientHttpResponse response) {
        Optional<Duration> retryAfterHeader = Optional.ofNullable(response.getHeaders().getFirst("Retry-After"))
                .flatMap(value -> parseRetryAfter(value));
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
            long epochSeconds = Long.parseLong(value);
            return Optional.of(Duration.between(Instant.now(), Instant.ofEpochSecond(epochSeconds)).isNegative()
                    ? Duration.ZERO
                    : Duration.between(Instant.now(), Instant.ofEpochSecond(epochSeconds)));
        } catch (NumberFormatException | java.time.DateTimeException exception) {
            return Optional.empty();
        }
    }
}
