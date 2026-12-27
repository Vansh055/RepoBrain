CREATE TABLE repositories (
    id UUID PRIMARY KEY,
    provider VARCHAR(32) NOT NULL,
    host VARCHAR(255) NOT NULL,
    external_repository_id BIGINT NOT NULL,
    owner VARCHAR(39) NOT NULL,
    name VARCHAR(100) NOT NULL,
    full_name VARCHAR(140) NOT NULL,
    description TEXT,
    default_branch VARCHAR(255),
    repository_url VARCHAR(2048) NOT NULL,
    visibility VARCHAR(16) NOT NULL,
    archived BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_repositories_provider_host_external_id
        UNIQUE (provider, host, external_repository_id),
    CONSTRAINT ck_repositories_provider
        CHECK (provider = 'GITHUB'),
    CONSTRAINT ck_repositories_owner_nonblank
        CHECK (BTRIM(owner) <> ''),
    CONSTRAINT ck_repositories_name_nonblank
        CHECK (BTRIM(name) <> ''),
    CONSTRAINT ck_repositories_full_name_nonblank
        CHECK (BTRIM(full_name) <> ''),
    CONSTRAINT ck_repositories_visibility
        CHECK (visibility IN ('PUBLIC', 'PRIVATE', 'INTERNAL')),
    CONSTRAINT ck_repositories_url_scheme
        CHECK (repository_url ~* '^https?://')
);

CREATE INDEX idx_repositories_provider_host_full_name
    ON repositories (provider, host, LOWER(full_name));

CREATE INDEX idx_repositories_archived_updated_at
    ON repositories (archived, updated_at DESC);
