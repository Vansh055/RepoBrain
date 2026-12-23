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
