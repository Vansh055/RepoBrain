package com.repobrain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "repositories", uniqueConstraints = @UniqueConstraint(
        name = "uq_repositories_provider_host_external_id",
        columnNames = {"provider", "host", "external_repository_id"}))
public class Repository {

    public static final String GITHUB_HOST = "github.com";

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false, columnDefinition = "uuid")
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "provider", nullable = false, length = 32)
    private RepositoryProvider provider;

    @Column(name = "host", nullable = false, length = 255)
    private String host;

    @Column(name = "external_repository_id", nullable = false)
    private Long externalRepositoryId;

    @Column(name = "owner", nullable = false, length = 39)
    private String owner;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "full_name", nullable = false, length = 140)
    private String fullName;

    @Column(name = "description", columnDefinition = "text")
    private String description;

    @Column(name = "default_branch", length = 255)
    private String defaultBranch;

    @Column(name = "repository_url", nullable = false, length = 2048)
    private String repositoryUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "visibility", nullable = false, length = 16)
    private RepositoryVisibility visibility;

    @Column(name = "archived", nullable = false)
    private boolean archived;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Repository() {
    }

    private Repository(
            Long externalRepositoryId,
            String owner,
            String name,
            String description,
            String defaultBranch,
            String repositoryUrl,
            RepositoryVisibility visibility,
            boolean archived) {
        this.provider = RepositoryProvider.GITHUB;
        this.host = GITHUB_HOST;
        this.externalRepositoryId = Objects.requireNonNull(externalRepositoryId);
        updateMetadata(owner, name, description, defaultBranch, repositoryUrl, visibility, archived);
    }

    public static Repository create(
            Long externalRepositoryId,
            String owner,
            String name,
            String description,
            String defaultBranch,
            String repositoryUrl,
            RepositoryVisibility visibility,
            boolean archived) {
        return new Repository(externalRepositoryId, owner, name, description, defaultBranch,
                repositoryUrl, visibility, archived);
    }

    public void updateMetadata(
            String owner,
            String name,
            String description,
            String defaultBranch,
            String repositoryUrl,
            RepositoryVisibility visibility,
            boolean archived) {
        this.owner = Objects.requireNonNull(owner).trim();
        this.name = Objects.requireNonNull(name).trim();
        this.fullName = this.owner + "/" + this.name;
        this.description = description;
        this.defaultBranch = defaultBranch;
        this.repositoryUrl = Objects.requireNonNull(repositoryUrl).trim();
        this.visibility = Objects.requireNonNull(visibility);
        this.archived = archived;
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

    public UUID getId() {
        return id;
    }

    public RepositoryProvider getProvider() {
        return provider;
    }

    public String getHost() {
        return host;
    }

    public Long getExternalRepositoryId() {
        return externalRepositoryId;
    }

    public String getOwner() {
        return owner;
    }

    public String getName() {
        return name;
    }

    public String getFullName() {
        return fullName;
    }

    public String getDescription() {
        return description;
    }

    public String getDefaultBranch() {
        return defaultBranch;
    }

    public String getRepositoryUrl() {
        return repositoryUrl;
    }

    public RepositoryVisibility getVisibility() {
        return visibility;
    }

    public boolean isArchived() {
        return archived;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
