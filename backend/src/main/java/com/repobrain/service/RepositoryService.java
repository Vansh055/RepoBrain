package com.repobrain.service;

import com.repobrain.dto.CreateRepositoryRequest;
import com.repobrain.dto.RepositoryResponse;
import com.repobrain.dto.UpdateRepositoryRequest;
import com.repobrain.entity.Repository;
import com.repobrain.entity.RepositoryProvider;
import com.repobrain.exception.DuplicateRepositoryException;
import com.repobrain.exception.RepositoryNotFoundException;
import com.repobrain.repository.RepositoryJpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class RepositoryService {

    private static final int MAX_PAGE_SIZE = 100;

    private final RepositoryJpaRepository repository;

    public RepositoryService(RepositoryJpaRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public RepositoryResponse register(CreateRepositoryRequest request) {
        if (repository.existsByProviderAndHostAndExternalRepositoryId(
                RepositoryProvider.GITHUB, Repository.GITHUB_HOST, request.externalRepositoryId())) {
            throw new DuplicateRepositoryException();
        }

        Repository newRepository = Repository.create(
                request.externalRepositoryId(),
                request.owner(),
                request.name(),
                request.description(),
                request.defaultBranch(),
                request.repositoryUrl(),
                request.visibility(),
                request.archived());

        return RepositoryResponse.from(repository.saveAndFlush(newRepository));
    }

    @Transactional(readOnly = true)
    public Page<RepositoryResponse> list(Pageable pageable) {
        if (pageable.getPageSize() > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("Page size must not exceed " + MAX_PAGE_SIZE);
        }
        return repository.findAll(pageable).map(RepositoryResponse::from);
    }

    @Transactional(readOnly = true)
    public RepositoryResponse get(UUID id) {
        return RepositoryResponse.from(findRepository(id));
    }

    @Transactional
    public RepositoryResponse update(UUID id, UpdateRepositoryRequest request) {
        Repository existing = findRepository(id);
        existing.updateMetadata(
                request.owner(),
                request.name(),
                request.description(),
                request.defaultBranch(),
                request.repositoryUrl(),
                request.visibility(),
                request.archived());
        return RepositoryResponse.from(repository.save(existing));
    }

    @Transactional
    public void delete(UUID id) {
        repository.delete(findRepository(id));
    }

    private Repository findRepository(UUID id) {
        return repository.findById(id).orElseThrow(() -> new RepositoryNotFoundException(id));
    }
}
