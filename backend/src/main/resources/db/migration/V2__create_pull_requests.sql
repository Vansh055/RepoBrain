CREATE TABLE pull_requests (
    id UUID PRIMARY KEY,
    repository_id UUID NOT NULL,
    external_pull_request_id BIGINT NOT NULL,
    number INTEGER NOT NULL,
    state VARCHAR(16) NOT NULL,
    draft BOOLEAN NOT NULL DEFAULT FALSE,
    title VARCHAR(512) NOT NULL,
    body TEXT,
    author_login VARCHAR(39) NOT NULL,
    base_ref VARCHAR(255) NOT NULL,
    head_ref VARCHAR(255) NOT NULL,
    head_commit_sha VARCHAR(40) NOT NULL,
    github_created_at TIMESTAMPTZ NOT NULL,
    github_updated_at TIMESTAMPTZ NOT NULL,
    closed_at TIMESTAMPTZ,
    merged_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT fk_pull_requests_repository FOREIGN KEY (repository_id)
        REFERENCES repositories (id) ON DELETE RESTRICT,
    CONSTRAINT uq_pull_requests_repository_external_id UNIQUE (repository_id, external_pull_request_id),
    CONSTRAINT uq_pull_requests_repository_number UNIQUE (repository_id, number),
    CONSTRAINT ck_pull_requests_external_id_positive CHECK (external_pull_request_id > 0),
    CONSTRAINT ck_pull_requests_number_positive CHECK (number > 0),
    CONSTRAINT ck_pull_requests_state CHECK (state IN ('OPEN', 'CLOSED', 'MERGED')),
    CONSTRAINT ck_pull_requests_title_nonblank CHECK (BTRIM(title) <> ''),
    CONSTRAINT ck_pull_requests_author_nonblank CHECK (BTRIM(author_login) <> ''),
    CONSTRAINT ck_pull_requests_base_ref_nonblank CHECK (BTRIM(base_ref) <> ''),
    CONSTRAINT ck_pull_requests_head_ref_nonblank CHECK (BTRIM(head_ref) <> ''),
    CONSTRAINT ck_pull_requests_head_sha_nonblank CHECK (BTRIM(head_commit_sha) <> ''),
    CONSTRAINT ck_pull_requests_merged_state CHECK (state <> 'MERGED' OR merged_at IS NOT NULL)
);

CREATE INDEX idx_pull_requests_repository_state_updated
    ON pull_requests (repository_id, state, github_updated_at DESC);
