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
