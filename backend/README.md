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
