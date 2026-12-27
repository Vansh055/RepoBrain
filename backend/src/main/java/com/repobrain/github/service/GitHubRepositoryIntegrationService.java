package com.repobrain.github.service;

import com.repobrain.dto.RepositoryResponse;
import com.repobrain.github.client.GitHubRepositoryClient;
import com.repobrain.github.dto.GitHubRepositoryResponse;
import com.repobrain.github.dto.ImportGitHubRepositoryRequest;
import com.repobrain.github.exception.GitHubApiException;
import com.repobrain.github.url.GitHubRepositoryUrlParser;
import com.repobrain.github.url.ParsedGitHubRepository;
import com.repobrain.service.RepositoryService;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class GitHubRepositoryIntegrationService {

    private final GitHubRepositoryClient gitHubClient;
    private final GitHubRepositoryUrlParser urlParser;
    private final GitHubRepositoryMapper mapper;
    private final RepositoryService repositoryService;

    public GitHubRepositoryIntegrationService(
            GitHubRepositoryClient gitHubClient,
            GitHubRepositoryUrlParser urlParser,
            GitHubRepositoryMapper mapper,
            RepositoryService repositoryService) {
        this.gitHubClient = gitHubClient;
        this.urlParser = urlParser;
        this.mapper = mapper;
        this.repositoryService = repositoryService;
    }

    public RepositoryResponse importRepository(ImportGitHubRepositoryRequest request) {
        ParsedGitHubRepository parsed = urlParser.parse(request.repositoryUrl());
        GitHubRepositoryResponse remote = gitHubClient.getRepository(parsed.owner(), parsed.name());
        return repositoryService.register(mapper.toCreateRequest(remote));
    }

    public RepositoryResponse synchronize(UUID id) {
        RepositoryResponse current = repositoryService.get(id);
        GitHubRepositoryResponse remote = gitHubClient.getRepositoryById(current.externalRepositoryId());
        if (remote.id() != current.externalRepositoryId()) {
            throw new GitHubApiException("GitHub returned a different repository identity.", 502);
        }
        return repositoryService.update(id, mapper.toUpdateRequest(remote));
    }
}
