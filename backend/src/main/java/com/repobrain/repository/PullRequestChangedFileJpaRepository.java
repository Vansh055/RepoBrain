package com.repobrain.repository;

import com.repobrain.entity.PullRequestChangedFile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PullRequestChangedFileJpaRepository extends JpaRepository<PullRequestChangedFile, UUID> {

    List<PullRequestChangedFile> findAllByPullRequest_IdOrderByFilenameAsc(UUID pullRequestId);

    void deleteAllByPullRequest_Id(UUID pullRequestId);
}
