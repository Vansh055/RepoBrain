CREATE TABLE pull_request_files (
    id UUID PRIMARY KEY,
    pull_request_id UUID NOT NULL,
    filename VARCHAR(1024) NOT NULL,
    previous_filename VARCHAR(1024),
    file_status VARCHAR(24) NOT NULL,
    additions INTEGER NOT NULL DEFAULT 0,
    deletions INTEGER NOT NULL DEFAULT 0,
    changes INTEGER NOT NULL DEFAULT 0,
    blob_sha VARCHAR(64),
    patch TEXT,
    patch_truncated BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_pull_request_files_pull_request FOREIGN KEY (pull_request_id)
        REFERENCES pull_requests (id) ON DELETE CASCADE,
    CONSTRAINT uq_pull_request_files_pull_request_filename UNIQUE (pull_request_id, filename),
    CONSTRAINT ck_pull_request_files_filename_nonblank CHECK (BTRIM(filename) <> ''),
    CONSTRAINT ck_pull_request_files_status CHECK (file_status IN ('added', 'removed', 'modified', 'renamed', 'copied', 'changed', 'unknown')),
    CONSTRAINT ck_pull_request_files_counts CHECK (additions >= 0 AND deletions >= 0 AND changes >= 0)
);

CREATE INDEX idx_pull_request_files_pull_request_filename
    ON pull_request_files (pull_request_id, filename);

CREATE TABLE pull_request_commits (
    id UUID PRIMARY KEY,
    pull_request_id UUID NOT NULL,
    commit_sha VARCHAR(40) NOT NULL,
    author_login VARCHAR(39),
    message TEXT NOT NULL,
    committed_at TIMESTAMPTZ,
    html_url VARCHAR(2048) NOT NULL,
    CONSTRAINT fk_pull_request_commits_pull_request FOREIGN KEY (pull_request_id)
        REFERENCES pull_requests (id) ON DELETE CASCADE,
    CONSTRAINT uq_pull_request_commits_pull_request_sha UNIQUE (pull_request_id, commit_sha),
    CONSTRAINT ck_pull_request_commits_sha_nonblank CHECK (BTRIM(commit_sha) <> ''),
    CONSTRAINT ck_pull_request_commits_url_scheme CHECK (html_url ~* '^https://')
);

CREATE INDEX idx_pull_request_commits_pull_request_committed_at
    ON pull_request_commits (pull_request_id, committed_at);
