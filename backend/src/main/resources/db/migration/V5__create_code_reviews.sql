CREATE TABLE code_reviews (
    id UUID PRIMARY KEY,
    pull_request_id UUID NOT NULL,
    status VARCHAR(16) NOT NULL,
    trigger_source VARCHAR(16) NOT NULL,
    reviewed_commit_sha VARCHAR(40) NOT NULL,
    model_provider VARCHAR(64),
    model_name VARCHAR(128),
    summary TEXT,
    started_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT fk_code_reviews_pull_request FOREIGN KEY (pull_request_id)
        REFERENCES pull_requests (id) ON DELETE RESTRICT,
    CONSTRAINT ck_code_reviews_status CHECK (status IN ('QUEUED', 'RUNNING', 'SUCCEEDED', 'FAILED', 'CANCELLED')),
    CONSTRAINT ck_code_reviews_trigger_source CHECK (trigger_source IN ('WEBHOOK', 'MANUAL', 'RETRY')),
    CONSTRAINT ck_code_reviews_sha_nonblank CHECK (BTRIM(reviewed_commit_sha) <> ''),
    CONSTRAINT ck_code_reviews_provider_nonblank CHECK (model_provider IS NULL OR BTRIM(model_provider) <> ''),
    CONSTRAINT ck_code_reviews_model_nonblank CHECK (model_name IS NULL OR BTRIM(model_name) <> ''),
    CONSTRAINT ck_code_reviews_timestamps CHECK (completed_at IS NULL OR started_at IS NULL OR completed_at >= started_at)
);

CREATE INDEX idx_code_reviews_pull_request_created
    ON code_reviews (pull_request_id, created_at DESC);
CREATE INDEX idx_code_reviews_status_created
    ON code_reviews (status, created_at);
CREATE UNIQUE INDEX uq_code_reviews_active_revision
    ON code_reviews (pull_request_id, reviewed_commit_sha)
    WHERE status IN ('QUEUED', 'RUNNING');

CREATE TABLE review_findings (
    id UUID PRIMARY KEY,
    code_review_id UUID NOT NULL,
    fingerprint VARCHAR(64) NOT NULL,
    file_path VARCHAR(1024) NOT NULL,
    start_line INTEGER,
    end_line INTEGER,
    severity VARCHAR(16) NOT NULL,
    category VARCHAR(32) NOT NULL,
    title VARCHAR(255) NOT NULL,
    description TEXT NOT NULL,
    suggested_change TEXT,
    CONSTRAINT fk_review_findings_code_review FOREIGN KEY (code_review_id)
        REFERENCES code_reviews (id) ON DELETE RESTRICT,
    CONSTRAINT uq_review_findings_review_fingerprint UNIQUE (code_review_id, fingerprint),
    CONSTRAINT ck_review_findings_fingerprint_nonblank CHECK (BTRIM(fingerprint) <> ''),
    CONSTRAINT ck_review_findings_path_nonblank CHECK (BTRIM(file_path) <> ''),
    CONSTRAINT ck_review_findings_title_nonblank CHECK (BTRIM(title) <> ''),
    CONSTRAINT ck_review_findings_description_nonblank CHECK (BTRIM(description) <> ''),
    CONSTRAINT ck_review_findings_lines CHECK (
        (start_line IS NULL AND end_line IS NULL)
        OR (start_line IS NOT NULL AND start_line > 0 AND (end_line IS NULL OR end_line >= start_line))
    ),
    CONSTRAINT ck_review_findings_severity CHECK (severity IN ('CRITICAL', 'HIGH', 'MEDIUM', 'LOW', 'INFO')),
    CONSTRAINT ck_review_findings_category CHECK (
        category IN ('BUG', 'SECURITY', 'PERFORMANCE', 'MAINTAINABILITY', 'STYLE', 'TEST', 'OTHER')
    )
);

CREATE INDEX idx_review_findings_review_severity
    ON review_findings (code_review_id, severity);
CREATE INDEX idx_review_findings_review_path
    ON review_findings (code_review_id, file_path);
