package com.repobrain.github.service;

import com.repobrain.dto.CreateRepositoryRequest;
import com.repobrain.dto.UpdateRepositoryRequest;
import com.repobrain.entity.RepositoryVisibility;
import com.repobrain.github.dto.GitHubRepositoryResponse;
import com.repobrain.github.exception.GitHubApiException;
import com.repobrain.github.exception.GitHubPrivateRepositoryUnsupportedException;
import com.repobrain.github.url.GitHubRepositoryUrlParser;
import com.repobrain.github.url.ParsedGitHubRepository;
import org.springframework.stereotype.Component;

@Component
public class GitHubRepositoryMapper {

    private final GitHubRepositoryUrlParser urlParser;

    public GitHubRepositoryMapper(GitHubRepositoryUrlParser urlParser) {
        this.urlParser = urlParser;
    }

    public CreateRepositoryRequest toCreateRequest(GitHubRepositoryResponse response) {
        ParsedGitHubRepository repository = validateAndParse(response);
        return new CreateRepositoryRequest(
                response.id(), repository.owner(), repository.name(), response.description(), response.defaultBranch(),
                repository.canonicalUrl(), RepositoryVisibility.PUBLIC, response.archived());
    }

    public UpdateRepositoryRequest toUpdateRequest(GitHubRepositoryResponse response) {
        ParsedGitHubRepository repository = validateAndParse(response);
        return new UpdateRepositoryRequest(
                repository.owner(), repository.name(), response.description(), response.defaultBranch(),
                repository.canonicalUrl(), RepositoryVisibility.PUBLIC, response.archived());
    }

    private ParsedGitHubRepository validateAndParse(GitHubRepositoryResponse response) {
        if (response == null || response.id() <= 0 || response.owner() == null
                || response.owner().login() == null || response.name() == null) {
            throw new GitHubApiException("GitHub returned invalid repository metadata.", 502);
        }
        if (response.privateRepository() || "internal".equalsIgnoreCase(response.visibility())) {
            throw new GitHubPrivateRepositoryUnsupportedException();
        }
        return urlParser.parse("https://github.com/" + response.owner().login() + "/" + response.name());
    }
}
