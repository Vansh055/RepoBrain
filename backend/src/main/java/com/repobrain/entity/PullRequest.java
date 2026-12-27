package com.repobrain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "pull_requests", uniqueConstraints = {
        @UniqueConstraint(name = "uq_pull_requests_repository_external_id",
                columnNames = {"repository_id", "external_pull_request_id"}),
        @UniqueConstraint(name = "uq_pull_requests_repository_number",
                columnNames = {"repository_id", "number"})
})
public class PullRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false, columnDefinition = "uuid")
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "repository_id", nullable = false, updatable = false)
    private Repository repository;

    @Column(name = "external_pull_request_id", nullable = false)
    private Long externalPullRequestId;

    @Column(name = "number", nullable = false)
    private Integer number;

    @Enumerated(EnumType.STRING)
    @Column(name = "state", nullable = false, length = 16)
    private PullRequestState state;

    @Column(name = "draft", nullable = false)
    private boolean draft;

    @Column(name = "title", nullable = false, length = 512)
    private String title;

    @Column(name = "body", columnDefinition = "text")
    private String body;

    @Column(name = "author_login", nullable = false, length = 39)
    private String authorLogin;

    @Column(name = "base_ref", nullable = false, length = 255)
    private String baseRef;

    @Column(name = "head_ref", nullable = false, length = 255)
    private String headRef;

    @Column(name = "head_commit_sha", nullable = false, length = 40)
    private String headCommitSha;

    @Column(name = "github_created_at", nullable = false)
    private Instant githubCreatedAt;

    @Column(name = "github_updated_at", nullable = false)
    private Instant githubUpdatedAt;

    @Column(name = "closed_at")
    private Instant closedAt;

    @Column(name = "merged_at")
    private Instant mergedAt;

    @Column(name = "files_truncated", nullable = false)
    private boolean filesTruncated;

    @Column(name = "commits_truncated", nullable = false)
    private boolean commitsTruncated;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected PullRequest() {
    }

    private PullRequest(
            Repository repository,
            Long externalPullRequestId,
            Integer number,
            PullRequestState state,
            boolean draft,
            String title,
            String body,
            String authorLogin,
            String baseRef,
            String headRef,
            String headCommitSha,
            Instant githubCreatedAt,
            Instant githubUpdatedAt,
            Instant closedAt,
            Instant mergedAt) {
        this.repository = Objects.requireNonNull(repository);
        this.externalPullRequestId = Objects.requireNonNull(externalPullRequestId);
        this.number = Objects.requireNonNull(number);
        updateMetadata(state, draft, title, body, authorLogin, baseRef, headRef, headCommitSha,
                githubCreatedAt, githubUpdatedAt, closedAt, mergedAt);
    }

    public static PullRequest create(
            Repository repository,
            Long externalPullRequestId,
            Integer number,
            PullRequestState state,
            boolean draft,
            String title,
            String body,
            String authorLogin,
            String baseRef,
            String headRef,
            String headCommitSha,
            Instant githubCreatedAt,
            Instant githubUpdatedAt,
            Instant closedAt,
            Instant mergedAt) {
        return new PullRequest(repository, externalPullRequestId, number, state, draft, title, body, authorLogin,
                baseRef, headRef, headCommitSha, githubCreatedAt, githubUpdatedAt, closedAt, mergedAt);
    }

    public void updateMetadata(
            PullRequestState state,
            boolean draft,
            String title,
            String body,
            String authorLogin,
            String baseRef,
            String headRef,
            String headCommitSha,
            Instant githubCreatedAt,
            Instant githubUpdatedAt,
            Instant closedAt,
            Instant mergedAt) {
        this.state = Objects.requireNonNull(state);
        this.draft = draft;
        this.title = Objects.requireNonNull(title).trim();
        this.body = body;
        this.authorLogin = Objects.requireNonNull(authorLogin).trim();
        this.baseRef = Objects.requireNonNull(baseRef).trim();
        this.headRef = Objects.requireNonNull(headRef).trim();
        this.headCommitSha = Objects.requireNonNull(headCommitSha).trim();
        this.githubCreatedAt = Objects.requireNonNull(githubCreatedAt);
        this.githubUpdatedAt = Objects.requireNonNull(githubUpdatedAt);
        this.closedAt = closedAt;
        this.mergedAt = mergedAt;
    }

    public void updateDetailSyncStatus(boolean filesTruncated, boolean commitsTruncated) {
        this.filesTruncated = filesTruncated;
        this.commitsTruncated = commitsTruncated;
    }

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        if (createdAt == null) {
            createdAt = now;
        }
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public Repository getRepository() { return repository; }
    public Long getExternalPullRequestId() { return externalPullRequestId; }
    public Integer getNumber() { return number; }
    public PullRequestState getState() { return state; }
    public boolean isDraft() { return draft; }
    public String getTitle() { return title; }
    public String getBody() { return body; }
    public String getAuthorLogin() { return authorLogin; }
    public String getBaseRef() { return baseRef; }
    public String getHeadRef() { return headRef; }
    public String getHeadCommitSha() { return headCommitSha; }
    public Instant getGithubCreatedAt() { return githubCreatedAt; }
    public Instant getGithubUpdatedAt() { return githubUpdatedAt; }
    public Instant getClosedAt() { return closedAt; }
    public Instant getMergedAt() { return mergedAt; }
    public boolean isFilesTruncated() { return filesTruncated; }
    public boolean isCommitsTruncated() { return commitsTruncated; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
