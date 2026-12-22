# RepoBrain backend

## Requirements

- Java 21
- Maven 3.6.3 or later

## Run

From this directory, start the service with `mvn spring-boot:run`. It listens on port 8080 by default; set `SERVER_PORT` to change it. Check `GET http://localhost:8080/api/v1/health` for the application status.

PostgreSQL settings are available through `DATABASE_URL`, `DATABASE_USERNAME`, and `DATABASE_PASSWORD`. Database auto-configuration is disabled in this foundation milestone, so PostgreSQL is not required to start the service. Enable the datasource and JPA auto-configuration when database-backed features are introduced.

Run checks with `mvn test` and build the executable jar with `mvn package`.
