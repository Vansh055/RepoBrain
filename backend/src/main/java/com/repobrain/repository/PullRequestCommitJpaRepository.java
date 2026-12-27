package com.repobrain.repository;

import com.repobrain.entity.PullRequestCommit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PullRequestCommitJpaRepository extends JpaRepository<PullRequestCommit, UUID> {

    List<PullRequestCommit> findAllByPullRequest_IdOrderByCommittedAtAsc(UUID pullRequestId);

    void deleteAllByPullRequest_Id(UUID pullRequestId);
}
