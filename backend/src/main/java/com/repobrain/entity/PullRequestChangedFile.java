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

import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "pull_request_files", uniqueConstraints = @UniqueConstraint(
        name = "uq_pull_request_files_pull_request_filename",
        columnNames = {"pull_request_id", "filename"}))
public class PullRequestChangedFile {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false, columnDefinition = "uuid")
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pull_request_id", nullable = false, updatable = false)
    private PullRequest pullRequest;

    @Column(name = "filename", nullable = false, length = 1024)
    private String filename;

    @Column(name = "previous_filename", length = 1024)
    private String previousFilename;

    @Column(name = "file_status", nullable = false, length = 24)
    private String status;

    @Column(name = "additions", nullable = false)
    private int additions;

    @Column(name = "deletions", nullable = false)
    private int deletions;

    @Column(name = "changes", nullable = false)
    private int changes;

    @Column(name = "blob_sha", length = 64)
    private String blobSha;

    @Column(name = "patch", columnDefinition = "text")
    private String patch;

    @Column(name = "patch_truncated", nullable = false)
    private boolean patchTruncated;

    protected PullRequestChangedFile() {
    }

    private PullRequestChangedFile(
            PullRequest pullRequest, String filename, String previousFilename, String status,
            int additions, int deletions, int changes, String blobSha, String patch, boolean patchTruncated) {
        this.pullRequest = Objects.requireNonNull(pullRequest);
        updateMetadata(filename, previousFilename, status, additions, deletions, changes,
                blobSha, patch, patchTruncated);
    }

    public static PullRequestChangedFile create(
            PullRequest pullRequest, String filename, String previousFilename, String status,
            int additions, int deletions, int changes, String blobSha, String patch, boolean patchTruncated) {
        return new PullRequestChangedFile(pullRequest, filename, previousFilename, status,
                additions, deletions, changes, blobSha, patch, patchTruncated);
    }

    public void updateMetadata(
            String filename, String previousFilename, String status,
            int additions, int deletions, int changes, String blobSha, String patch, boolean patchTruncated) {
        this.filename = Objects.requireNonNull(filename).trim();
        this.previousFilename = previousFilename;
        this.status = Objects.requireNonNull(status);
        this.additions = additions;
        this.deletions = deletions;
        this.changes = changes;
        this.blobSha = blobSha;
        this.patch = patch;
        this.patchTruncated = patchTruncated;
    }

    public UUID getId() { return id; }
    public PullRequest getPullRequest() { return pullRequest; }
    public String getFilename() { return filename; }
    public String getPreviousFilename() { return previousFilename; }
    public String getStatus() { return status; }
    public int getAdditions() { return additions; }
    public int getDeletions() { return deletions; }
    public int getChanges() { return changes; }
    public String getBlobSha() { return blobSha; }
    public String getPatch() { return patch; }
    public boolean isPatchTruncated() { return patchTruncated; }
}
