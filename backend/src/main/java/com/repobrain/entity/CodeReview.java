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
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "code_reviews")
public class CodeReview {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false, columnDefinition = "uuid")
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pull_request_id", nullable = false, updatable = false)
    private PullRequest pullRequest;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    private CodeReviewStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "trigger_source", nullable = false, length = 16)
    private ReviewTriggerSource triggerSource;

    @Column(name = "reviewed_commit_sha", nullable = false, length = 40)
    private String reviewedCommitSha;

    @Column(name = "model_provider", length = 64)
    private String modelProvider;

    @Column(name = "model_name", length = 128)
    private String modelName;

    @Column(name = "summary", columnDefinition = "text")
    private String summary;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected CodeReview() {
    }

    private CodeReview(PullRequest pullRequest, String reviewedCommitSha, ReviewTriggerSource triggerSource) {
        this.pullRequest = Objects.requireNonNull(pullRequest);
        this.reviewedCommitSha = requireText(reviewedCommitSha, "reviewedCommitSha", 40);
        this.triggerSource = Objects.requireNonNull(triggerSource);
        this.status = CodeReviewStatus.RUNNING;
        this.startedAt = Instant.now();
    }

    public static CodeReview start(PullRequest pullRequest, String reviewedCommitSha, ReviewTriggerSource triggerSource) {
        return new CodeReview(pullRequest, reviewedCommitSha, triggerSource);
    }

    public void succeed(String summary, String modelProvider, String modelName) {
        this.status = CodeReviewStatus.SUCCEEDED;
        this.summary = summary;
        this.modelProvider = optionalText(modelProvider, 64);
        this.modelName = optionalText(modelName, 128);
        this.completedAt = Instant.now();
    }

    public void fail() {
        this.status = CodeReviewStatus.FAILED;
        this.completedAt = Instant.now();
    }

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    private static String requireText(String value, String name, int maxLength) {
        String normalized = Objects.requireNonNull(value, name).trim();
        if (normalized.isEmpty() || normalized.length() > maxLength) {
            throw new IllegalArgumentException(name + " must contain 1 to " + maxLength + " characters");
        }
        return normalized;
    }

    private static String optionalText(String value, int maxLength) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return requireText(value, "model metadata", maxLength);
    }

    public UUID getId() { return id; }
    public PullRequest getPullRequest() { return pullRequest; }
    public CodeReviewStatus getStatus() { return status; }
    public ReviewTriggerSource getTriggerSource() { return triggerSource; }
    public String getReviewedCommitSha() { return reviewedCommitSha; }
    public String getModelProvider() { return modelProvider; }
    public String getModelName() { return modelName; }
    public String getSummary() { return summary; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getCompletedAt() { return completedAt; }
    public Instant getCreatedAt() { return createdAt; }
}
