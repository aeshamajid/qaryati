
# Qaryati

Palestinian Villages Knowledge Platform  
Advanced Software Engineering - Fall 2026

## Technology Stack

- Java 21
- Spring Boot
- Maven
- PostgreSQL 17
- Flyway
- Spring Data JPA
- Spring Security
- Docker and Docker Compose

## Running the Application with Docker

### Prerequisites

- Docker Desktop or Docker Engine
- Docker Compose
- Git

### 1. Clone the Repository

```bash
git clone https://github.com/aeshamajid/qaryati.git
cd qaryati
```

### 2. Configure Environment Variables

Create a `.env` file in the project root using `.env.example` as a template.

On Windows PowerShell:

```powershell
Copy-Item .env.example .env
```

Configure the following variables:

- `QARYATI_DB_PASSWORD`: PostgreSQL password.
- `QARYATI_ADMIN_EMAIL`: Initial administrator email.
- `QARYATI_ADMIN_PASSWORD`: Initial administrator password.

Replace the example passwords with secure passwords.

Never commit the `.env` file or real credentials to Git.

### 3. Build and Start the Application

```bash
docker compose up --build -d
```

Docker Compose starts both the Spring Boot application and PostgreSQL database.

Flyway automatically creates and updates the database schema.

An initial administrator account is created when the users table is empty and administrator credentials are provided.

### 4. Service Ports

| Service | Host Port | Container Port |
|---------|-----------|----------------|
| Spring Boot | 8081 | 8081 |
| PostgreSQL | 5433 | 5432 |

Base API URL:

```text
http://localhost:8081/api/v1
```

### 5. Check Service Status

```bash
docker compose ps
```

View application logs:

```bash
docker compose logs -f app
```

### 6. Verify the Application

Public endpoint:

```bash
curl http://localhost:8081/api/v1/villages
```

Protected endpoint:

```bash
curl -u admin@qaryati.com http://localhost:8081/api/v1/users
```

Use the configured administrator email and password.

### 7. Stop the Application

```bash
docker compose down
```

Database data is preserved in a named Docker volume.

Do not use `docker compose down -v` unless you intentionally want to delete the database data.

## Local Development

For development using IntelliJ IDEA, start only the database:

```bash
docker compose up -d db
```

Make sure the Docker application container is stopped before running Spring Boot locally:

```bash
docker compose stop app
```

Local development requires Java 21.

Run the application using IntelliJ IDEA or Maven:

```powershell
.\mvnw.cmd spring-boot:run
```

## Running Automated Tests

The tests use a separate PostgreSQL database named `qaryati_test_db`.

Create the test database if it does not already exist:

```bash
docker compose exec db psql -U qaryati_user -d postgres -c "CREATE DATABASE qaryati_test_db;"
```

Run the tests on Windows PowerShell:

```powershell
$env:QARYATI_TEST_DB_URL = "jdbc:postgresql://localhost:5433/qaryati_test_db"
.\mvnw.cmd clean verify
```

The test database is separate from the main application database.

## Docker Verification Results

The Docker setup was verified successfully with:

- Spring Boot and PostgreSQL running in separate containers.
- Successful startup using an existing database.
- Successful startup using a fresh, empty database.
- All 17 Flyway migrations applied successfully.
- Automatic initial administrator creation.
- Successful public API requests.
- Successful authenticated API requests.
- 248 automated tests passed.
- Zero test failures, errors, or skipped tests.

## Security Note

The provided Docker configuration is intended for local development and project demonstration. Production deployment requires additional security hardening, including HTTPS and restricted database access.
