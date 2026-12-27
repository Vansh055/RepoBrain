# RepoBrain database architecture

**Status:** Implemented foundation for repositories, pull requests, pull request details, code reviews, and review findings. Repository-file indexing remains design-only.

## Design goals

- Use UUID primary keys for all RepoBrain-owned records. Keep GitHub identifiers in separate external-ID columns.
- Keep repository identity stable across renames by deduplicating on the provider, host, and GitHub repository ID rather than the mutable owner/name.
- Scope pull request identity to its repository and protect both GitHub's numeric ID and PR number from duplicate ingestion.
- Preserve review history and make findings traceable to the PR revision reviewed.
- Keep initial indexing metadata small. Add chunk storage and vector search after chunking and embedding choices are established.

## Entity relationships

```mermaid
erDiagram
    REPOSITORY ||--o{ PULL_REQUEST : tracks
    PULL_REQUEST ||--o{ PULL_REQUEST_FILE : changes
    PULL_REQUEST ||--o{ PULL_REQUEST_COMMIT : includes
    REPOSITORY ||--o{ REPOSITORY_FILE : indexes
    PULL_REQUEST ||--o{ CODE_REVIEW : receives
    CODE_REVIEW ||--o{ REVIEW_FINDING : contains

    REPOSITORY {
        uuid id PK
        string provider
        string host
        bigint external_repository_id
        string owner
        string name
        string full_name
        string default_branch
        string indexing_status
        timestamptz created_at
        timestamptz updated_at
        timestamptz last_indexed_at
    }
    PULL_REQUEST {
        uuid id PK
        uuid repository_id FK
        bigint external_pull_request_id
        integer number
        string state
        boolean draft
        string title
        string head_commit_sha
        string base_ref
        string head_ref
        string author_login
        timestamptz github_created_at
        timestamptz github_updated_at
        timestamptz merged_at
    }
    PULL_REQUEST_FILE {
        uuid id PK
        uuid pull_request_id FK
        string filename
        string previous_filename
        string file_status
        integer additions
        integer deletions
        integer changes
        string blob_sha
        text patch
        boolean patch_truncated
    }
    PULL_REQUEST_COMMIT {
        uuid id PK
        uuid pull_request_id FK
        string commit_sha
        string author_login
        text message
        timestamptz committed_at
        string html_url
    }
    CODE_REVIEW {
        uuid id PK
        uuid pull_request_id FK
        string status
        string trigger_source
        string reviewed_commit_sha
        string model_provider
        string model_name
        text summary
        timestamptz started_at
        timestamptz completed_at
        timestamptz created_at
    }
    REVIEW_FINDING {
        uuid id PK
        uuid code_review_id FK
        string fingerprint
        string file_path
        integer start_line
        integer end_line
        string severity
        string category
        string title
        text description
        text suggested_change
    }
    REPOSITORY_FILE {
        uuid id PK
        uuid repository_id FK
        string file_path
        string blob_sha
        string indexed_commit_sha
        string language
        bigint size_bytes
        timestamptz indexed_at
    }
```

Each relationship is one-to-many. Child rows hold the foreign key; service code should load the relationships it needs instead of relying on broad implicit JPA collection loading. UUIDs are internal identifiers. `external_repository_id` and `external_pull_request_id` are GitHub identifiers and must never be used as RepoBrain primary keys.

## Proposed tables

Use PostgreSQL native `UUID` primary keys and `TIMESTAMPTZ` for instants. Entity identifiers should use Java `UUID` and Hibernate's standard UUID generation through JPA `@GeneratedValue(strategy = GenerationType.UUID)`; do not add a custom generator. Keep GitHub numeric identifiers in separate `BIGINT` external-ID columns. Use `TEXT` for unbounded descriptions and summaries, and bounded `VARCHAR` for identifiers, names, states, and paths. Map Java enums as strings (`EnumType.STRING`); do not use PostgreSQL enum types in the first schema so adding a state can be handled with a normal migration.

### `repositories`

Fields are `id`, `provider`, `host`, `external_repository_id`, `owner`, `name`, `full_name`, optional `description`, optional `default_branch`, `repository_url`, `visibility`, `archived`, `created_at`, and `updated_at`. The repository-management module currently supports GitHub.com; provider and host remain explicit so external ID namespaces are clear and a later integration can extend them. Normalize `host` to lowercase and store the canonical full name for display and lookup.

Constraints and indexes:

- `UNIQUE (provider, host, external_repository_id)` prevents duplicate ingestion of the same remote repository, including after a rename.
- Require non-empty `owner`, `name`, and `full_name`; require a non-empty provider and host.
- Index `(provider, host, lower(full_name))` for case-insensitive name lookup and `(archived, updated_at DESC)` for active/archive listings. Do not use the name as the primary duplicate key because it can change.
- Restrict `repository_url` to HTTP(S) URLs and use a string-backed visibility value: `PUBLIC`, `PRIVATE`, or `INTERNAL`.
- Keep `archived` as a boolean metadata flag. Indexing state belongs with the later indexing workflow, not the initial repository management record.

### `pull_requests`

Suggested fields are `id`, `repository_id`, `external_pull_request_id`, `number`, `state`, `draft`, `title`, optional `body`, `author_login`, `base_ref`, `head_ref`, `head_commit_sha`, `github_created_at`, `github_updated_at`, optional `closed_at` and `merged_at`, plus local `created_at` and `updated_at` audit timestamps. `head_commit_sha` identifies the revision that a later review should analyze.

Constraints and indexes:

- `repository_id` is a required foreign key to `repositories`.
- `UNIQUE (repository_id, external_pull_request_id)` and `UNIQUE (repository_id, number)` provide independent duplicate guards for GitHub's PR ID and repository-scoped PR number.
- Require `number > 0`; index `(repository_id, state, github_updated_at DESC)` for a repository's recent open/closed PRs.
- Candidate `state` values: `OPEN`, `CLOSED`, `MERGED`. Keep draft as a separate boolean because draft is an orthogonal PR property.

### `pull_request_files` and `pull_request_commits`

Store the current GitHub detail snapshot in child rows so file metadata and commit metadata can be queried without loading a large JSON document. `pull_request_files` contains `filename`, optional `previous_filename`, GitHub file status, additions, deletions, changes, optional blob SHA, optional patch, and `patch_truncated`. A missing patch is valid for binary or otherwise unavailable diffs. When RepoBrain omits an oversized patch, set `patch_truncated` so clients can distinguish that case. Enforce `UNIQUE (pull_request_id, filename)` and non-negative change counts.

`pull_request_commits` contains the GitHub commit SHA, optional GitHub author login, commit message, optional authored commit time, and GitHub HTML URL. Enforce `UNIQUE (pull_request_id, commit_sha)`. These are current snapshots refreshed with a PR; they are not a separate repository-wide commit history. Both child tables reference `pull_requests` and may cascade when an individual PR is removed. Repository deletion remains restricted through the PR foreign key.

For bounded REST requests, PR metadata sync reads at most 500 entries per request. Individual detail sync reads at most 3,000 changed files, 250 commits, and 2 MiB of patch text (with a 100,000-character per-file patch ceiling). Persist `files_truncated` and `commits_truncated` on the PR when a snapshot is capped or patch content is omitted. A missing GitHub patch with `patch_truncated = false` means GitHub did not provide a patch.

### `code_reviews`

Suggested fields are `id`, `pull_request_id`, `status`, `trigger_source`, `reviewed_commit_sha`, optional `model_provider` and `model_name`, optional `summary`, `started_at`, `completed_at`, and `created_at`. The reviewed commit prevents a result from being mistaken for a review of a newer PR revision. Model metadata records provenance without storing provider credentials.

Constraints and indexes:

- Require a foreign key to `pull_requests` and a non-empty reviewed commit SHA once a review starts.
- Check that `completed_at` is null or not earlier than `started_at`.
- Index `(pull_request_id, created_at DESC)` for review history and `(status, created_at)` for locating queued or failed work.
- Candidate `status` values: `QUEUED`, `RUNNING`, `SUCCEEDED`, `FAILED`, `CANCELLED`. Candidate `trigger_source` values: `WEBHOOK`, `MANUAL`, `RETRY`.

### `review_findings`

Suggested fields are `id`, `code_review_id`, `fingerprint`, `file_path`, `start_line`, optional `end_line`, `severity`, `category`, `title`, `description`, and optional `suggested_change`. Keep paths relative to the repository root. Do not persist full source snippets here; the repository file and reviewed commit are sufficient context for locating code, and snippets can duplicate sensitive repository content.

Constraints and indexes:

- Require a foreign key to `code_reviews` and non-empty fingerprint/path/title. A finding may omit its line range when a patch does not provide a safe location; when present, `start_line > 0` and `end_line IS NULL OR end_line >= start_line`.
- `UNIQUE (code_review_id, fingerprint)` makes finding insertion idempotent within one review while allowing the same issue to appear in another review.
- Index `(code_review_id, severity)` and `(code_review_id, file_path)` for review result views.
- Candidate `severity` values: `INFO`, `LOW`, `MEDIUM`, `HIGH`, `CRITICAL`. Candidate `category` values: `BUG`, `SECURITY`, `PERFORMANCE`, `MAINTAINABILITY`, `STYLE`, `TEST`, `OTHER`.
- Compute the fingerprint deterministically from normalized finding identity (for example path, range, category, and normalized title) and the reviewed revision. Keep its algorithm versionable in application code.

### `repository_files`

Represent the current indexed file snapshot, not the full Git history. Suggested fields are `id`, `repository_id`, `file_path`, `blob_sha`, `indexed_commit_sha`, optional `language`, `size_bytes`, and `indexed_at`. Store metadata and content identity now; defer source text and chunk records until the indexing design is implemented.

Constraints and indexes:

- Require a foreign key to `repositories`, a normalized repository-relative path, non-negative `size_bytes`, and non-empty blob and commit identifiers when indexed.
- `UNIQUE (repository_id, file_path)` prevents duplicate current file rows for one repository. A later snapshot-history model can replace this with a commit-scoped key if historical file versions become necessary.
- The unique key supports path lookup. Add `(repository_id, indexed_commit_sha)` only if measured sync queries need it.

Foreign keys should use restrictive deletion by default so deleting a repository or PR cannot silently erase review history. Define explicit retention/deletion behavior in the service layer before adding destructive operations.

## Future indexing and vector search

When repository indexing is implemented, add a separate `code_chunks` table referencing `repository_files`. A chunk should carry its source commit, ordinal, line range, content hash, and chunk text (or a separately designed content store). Use a unique key such as `(repository_file_id, indexed_commit_sha, ordinal)` for idempotent re-indexing.

Add pgvector only when the embedding model and vector dimension are chosen. Store embeddings on chunks or in a one-to-one chunk embedding table, record the model/version with each embedding, and use a matching `vector(N)` dimension. Select HNSW or IVFFlat after measuring corpus size and retrieval needs. Manage the pgvector extension and schema through explicit migrations; do not let Hibernate create or alter vector schema.

## Persistence and migration approach

The application uses Spring Data JPA and Flyway. Versioned SQL migrations live under `backend/src/main/resources/db/migration`, the classpath location configured by `spring.flyway.locations`. `V1__create_repositories.sql` creates the repository table. Name later files `V<version>__<description>.sql`, for example `V2__create_pull_requests.sql`; use increasing versions and an underscore between the version and description. Add each table, constraint, and index alongside the first entity that needs it. Do not add a no-op migration or placeholder business table.

Spring Boot runs Flyway migrations before creating the JPA `EntityManagerFactory`. Keep `spring.jpa.hibernate.ddl-auto=validate`: after Flyway has applied available migrations, Hibernate checks that mapped entities match the resulting schema. Hibernate must not create or update schema objects. Treat applied migration files as immutable; make later schema changes in a new migration. Current persistence migrations are `V1__create_repositories.sql`, `V2__create_pull_requests.sql`, `V3__create_pull_request_details.sql`, `V4__track_pull_request_detail_limits.sql`, and `V5__create_code_reviews.sql`. The code review migration creates review history and findings, including a partial unique index that prevents concurrent reviews of the same PR revision. Configure indexes and uniqueness constraints in SQL migrations so their behavior remains visible and reviewable.

Map database constraints to service-level validation for useful API errors, but keep database constraints as the final concurrency-safe guard. Repositories should expose focused queries for external identity and review history; services should coordinate GitHub ingestion, review state transitions, and finding writes. Controllers should continue to use DTOs rather than expose persistence entities.
