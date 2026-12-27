package com.repobrain.repository;

import com.repobrain.entity.PullRequest;
import com.repobrain.entity.PullRequestState;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PullRequestJpaRepository extends JpaRepository<PullRequest, UUID> {

    Page<PullRequest> findAllByRepository_Id(UUID repositoryId, Pageable pageable);

    Page<PullRequest> findAllByRepository_IdAndState(
            UUID repositoryId, PullRequestState state, Pageable pageable);

    Optional<PullRequest> findByRepository_IdAndExternalPullRequestId(UUID repositoryId, long externalId);

    Optional<PullRequest> findByRepository_IdAndNumber(UUID repositoryId, int number);

    Optional<PullRequest> findByIdAndRepository_Id(UUID id, UUID repositoryId);
}
