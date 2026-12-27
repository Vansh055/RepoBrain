package com.repobrain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "pull_request_commits", uniqueConstraints = @UniqueConstraint(
        name = "uq_pull_request_commits_pull_request_sha",
        columnNames = {"pull_request_id", "commit_sha"}))
public class PullRequestCommit {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false, columnDefinition = "uuid")
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pull_request_id", nullable = false, updatable = false)
    private PullRequest pullRequest;

    @Column(name = "commit_sha", nullable = false, length = 40)
    private String commitSha;

    @Column(name = "author_login", length = 39)
    private String authorLogin;

    @Column(name = "message", nullable = false, columnDefinition = "text")
    private String message;

    @Column(name = "committed_at")
    private Instant committedAt;

    @Column(name = "html_url", nullable = false, length = 2048)
    private String htmlUrl;

    protected PullRequestCommit() {
    }

    private PullRequestCommit(
            PullRequest pullRequest, String commitSha, String authorLogin,
            String message, Instant committedAt, String htmlUrl) {
        this.pullRequest = Objects.requireNonNull(pullRequest);
        updateMetadata(commitSha, authorLogin, message, committedAt, htmlUrl);
    }

    public static PullRequestCommit create(
            PullRequest pullRequest, String commitSha, String authorLogin,
            String message, Instant committedAt, String htmlUrl) {
        return new PullRequestCommit(pullRequest, commitSha, authorLogin, message, committedAt, htmlUrl);
    }

    public void updateMetadata(
            String commitSha, String authorLogin, String message, Instant committedAt, String htmlUrl) {
        this.commitSha = Objects.requireNonNull(commitSha).trim();
        this.authorLogin = authorLogin;
        this.message = Objects.requireNonNull(message);
        this.committedAt = committedAt;
        this.htmlUrl = Objects.requireNonNull(htmlUrl);
    }

    public UUID getId() { return id; }
    public PullRequest getPullRequest() { return pullRequest; }
    public String getCommitSha() { return commitSha; }
    public String getAuthorLogin() { return authorLogin; }
    public String getMessage() { return message; }
    public Instant getCommittedAt() { return committedAt; }
    public String getHtmlUrl() { return htmlUrl; }
}
