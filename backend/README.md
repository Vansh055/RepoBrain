# RepoBrain backend

## Requirements

- Java 21
- Maven 3.6.3 or later

## Run

From this directory, start the service with `mvn spring-boot:run`. It listens on port 8081 by default; set `SERVER_PORT` to change it. Check `GET http://localhost:8081/api/v1/health` for the application status.

## PostgreSQL setup

Install and start PostgreSQL locally, then create the `repobrain_db` database and a database user. Set these environment variables before starting the backend:

- `DB_URL` (optional; defaults to `jdbc:postgresql://localhost:5432/repobrain_db`)
- `DB_USERNAME` (required)
- `DB_PASSWORD` (required)

For a PowerShell session, set `$env:DB_URL` if you need a non-default URL, and set `$env:DB_USERNAME` and `$env:DB_PASSWORD` to your local database credentials. Do not commit credentials or place them in tracked configuration files. JPA validates the schema on startup. Actuator health, including the database component, is available locally at `http://127.0.0.1:8082/actuator/health`; detailed health output is bound to loopback only. The application API remains on port 8081.

Run checks with `mvn test` and build the executable jar with `mvn package`.

## Repository analysis

Repository analysis runs synchronously against a local checkout already present inside the configured workspace. GitHub import and synchronization store repository metadata only; they do not clone source code. The analysis engine accepts a repository's internal RepoBrain UUID and a path relative to the workspace root, so it can later support source checkouts from providers other than GitHub.

Set `REPOBRAIN_ANALYSIS_ROOT` to the directory containing local checkouts. It defaults to `./workspaces` relative to the backend process working directory. Absolute request paths, `..` traversal, and paths resolving outside this root are rejected. Source code is read as text only and is never executed. Symlink directories are not followed, and files are checked again before being read.

The current defaults limit an analysis to 5,000 files, directory depth 64, 1 MiB per file, and 50 MiB total source reads. `.git`, dependency/build output, generated, minified, binary, and other non-source content is filtered. Languages are identified by file extension. Java files are parsed with JavaParser using the Java 21 grammar; malformed source and unreadable files produce diagnostics while the rest of the analysis continues. Analysis results include relative file paths, sizes, SHA-256 hashes, language counts, directory counts, and extracted Java declarations. Source contents are not returned or persisted.

Analysis results are held in a bounded in-memory cache (16 results by default). They are lost when the backend restarts and older results are evicted when the cache reaches capacity. This avoids adding database tables before the repository-file and analysis persistence model is designed.

| Method | Path | Description | Success |
| --- | --- | --- | --- |
| `POST` | `/api/v1/repositories/{repositoryId}/analysis` | Analyze a local checkout associated with a registered repository | `201 Created`, body contains the result and `Location` header |
| `GET` | `/api/v1/repository-analyses/{analysisId}` | Retrieve a result from the in-memory cache | `200 OK` |

Start an analysis by passing a workspace-relative checkout directory:

```http
POST /api/v1/repositories/6e68fcd0-07e2-4ca6-a722-89ec23e3b523/analysis
Content-Type: application/json

{"sourcePath":"acme/widget"}
```

The API returns an `analysisId` used for retrieval. A missing registered repository or local directory returns `404`; invalid or unsafe paths and request validation errors return `400`. The request is synchronous, so very large repositories can take longer to respond until an asynchronous job model is introduced.

## Repository management API

The versioned API is available under `/api/v1/repositories`. Repository IDs in the API are internal UUIDs; GitHub's numeric repository ID is supplied separately when registering a repository.

| Method | Path | Description | Success |
| --- | --- | --- | --- |
| `POST` | `/api/v1/repositories` | Register a GitHub repository | `201 Created` with a `Location` header and response body |
| `GET` | `/api/v1/repositories?page=0&size=20` | List repositories, sorted by most recently updated | `200 OK` with a paged response |
| `GET` | `/api/v1/repositories/{id}` | Retrieve a repository by internal UUID | `200 OK` |
| `PUT` | `/api/v1/repositories/{id}` | Replace editable repository metadata | `200 OK` |
| `DELETE` | `/api/v1/repositories/{id}` | Delete a repository | `204 No Content` |
| `POST` | `/api/v1/repositories/import` | Import a public GitHub repository by URL | `201 Created` with a `Location` header and response body |
| `POST` | `/api/v1/repositories/{id}/sync` | Refresh metadata from GitHub | `200 OK` |

Registration requires `externalRepositoryId`, `owner`, `name`, `repositoryUrl`, and `visibility`. Optional metadata includes `description`, `defaultBranch`, and `archived` (defaults to `false`). `externalRepositoryId` must be positive, text values are bounded by the schema limits, and repository URLs must use HTTP or HTTPS. Visibility is `PUBLIC`, `PRIVATE`, or `INTERNAL`. Updates accept editable metadata only; provider, host, external ID, internal ID, and timestamps are managed by the server. Listing accepts a zero-based `page` and a `size` from 1 through 100.

Example registration:

```json
{
  "externalRepositoryId": 123456789,
  "owner": "acme",
  "name": "widget",
  "description": "Example repository",
  "defaultBranch": "main",
  "repositoryUrl": "https://github.com/acme/widget",
  "visibility": "PRIVATE",
  "archived": false
}
```

Errors use a consistent JSON shape with `timestamp`, `status`, `error`, `message`, `path`, and `fieldErrors`. Validation and malformed requests return `400`, missing repositories return `404`, duplicate or conflicting repository records return `409`, and unexpected failures return a generic `500` message. Responses do not include SQL, stack traces, credentials, or internal exception details.

## GitHub integration

Repository import supports public repositories hosted at `github.com`. The submitted URL must use HTTPS and identify exactly one owner and repository; credentials, custom ports, query strings, fragments, encoded path segments, and lookalike hosts are rejected. Repository metadata is fetched from the GitHub REST API and stored through the existing repository service. Importing an already registered GitHub repository returns `409`. Synchronization fetches by GitHub's stable numeric repository ID, so it can apply a rename to the stored owner and name.

`GITHUB_TOKEN` is optional. Without it, public repository import and synchronization use GitHub's unauthenticated API allowance. Set it in the current PowerShell session to use a token and receive the authenticated API rate allowance:

```powershell
$env:GITHUB_TOKEN = '<GitHub token with public repository read access>'
```

RepoBrain sends the token only to `https://api.github.com` as a bearer token. Keep it in the environment and never commit it. Tokens do not enable private repository import; private and internal repositories are rejected. The client uses a 3 second connection timeout and a 5 second response timeout.

Import a repository:

```http
POST /api/v1/repositories/import
Content-Type: application/json

{"repositoryUrl":"https://github.com/acme/widget"}
```

Synchronize metadata using the internal RepoBrain UUID returned by import:

```http
POST /api/v1/repositories/6e68fcd0-07e2-4ca6-a722-89ec23e3b523/sync
```

GitHub errors use the same error response structure. Invalid URLs return `400`, inaccessible or missing remote repositories return `404`, private repositories return `422`, rate limits return `429` with a `Retry-After` header when GitHub provides a retry time, upstream API errors return `502`, and GitHub timeouts or server outages return `503`. Error responses do not include GitHub response bodies or token data.

## Pull request management API

Pull requests are stored with an internal UUID and separate GitHub pull request ID and number, scoped to the imported RepoBrain repository. The `pull_requests` table uses Flyway `V2`; changed-file and commit snapshots use `V3`; detail cap flags use `V4`. Hibernate continues to use `ddl-auto=validate`.

| Method | Path | Description | Success |
| --- | --- | --- | --- |
| `GET` | `/api/v1/repositories/{repositoryId}/pull-requests?page=0&size=20&state=OPEN` | List stored PR metadata, optionally filtered by `OPEN`, `CLOSED`, or `MERGED` | `200 OK` |
| `POST` | `/api/v1/repositories/{repositoryId}/pull-requests/import` | Import one PR by its GitHub number, including file and commit snapshots | `201 Created` with a `Location` header |
| `POST` | `/api/v1/repositories/{repositoryId}/pull-requests/sync` | Synchronize repository PR metadata from GitHub | `200 OK` with processed count and cap indicator |
| `GET` | `/api/v1/pull-requests/{id}` | Retrieve stored PR metadata, changed files, patches and commits | `200 OK` |
| `POST` | `/api/v1/pull-requests/{id}/sync` | Refresh PR metadata, changed files and commits | `200 OK` |

Import a PR using its number within the registered repository:

```http
POST /api/v1/repositories/6e68fcd0-07e2-4ca6-a722-89ec23e3b523/pull-requests/import
Content-Type: application/json

{"number":42}
```

Repository sync fetches at most 500 PR records per request and updates metadata idempotently using the GitHub ID and repository-scoped PR number. Use the individual PR sync endpoint to refresh its changed-file and commit snapshot. Those endpoints fetch at most 3,000 files, 250 commits, and 2 MiB of patch text; patches over 100,000 characters are omitted. A missing patch is valid, and `patchTruncated` indicates when RepoBrain omitted an oversized patch. The response includes `filesTruncated` and `commitsTruncated` when the corresponding snapshot hit a configured cap.

GitHub pagination is explicit and bounded. Rate limits and transient upstream failures use the existing GitHub error responses. Only public GitHub repositories are supported by this module; private and internal repositories return `422`. Duplicate imports update the existing repository-scoped PR instead of creating another record. Invalid PR numbers return `400`, unknown local PR UUIDs return `404`, and conflicting GitHub identities return `409`.
