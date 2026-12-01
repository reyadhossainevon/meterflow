# MeterFlow

Usage-based SaaS billing system built with Java 21, Spring Boot 4, Spring Modulith, Spring Data JPA, Thymeleaf, and PostgreSQL.

## Prerequisites

- Java 21
- Docker & Docker Compose

## Setup

1. Copy the example environment file and set your local credentials:

   ```bash
   cp .env.example .env
   ```

2. Start PostgreSQL:

   ```bash
   docker compose up -d postgres
   ```

3. Build and run tests (with the `.env` variables exported in your shell):

   ```bash
   ./mvnw test
   ```

   On Windows PowerShell:

   ```powershell
   .\mvnw.cmd test
   ```

4. Start the application:

   ```bash
   ./mvnw spring-boot:run
   ```

## Profiles

- **default** (`application.yml`): production-safe defaults (`ddl-auto: validate`, environment-variable PostgreSQL configuration).
- **dev** (`application-dev.yml`): SQL logging, `ddl-auto: update`, uncached Thymeleaf templates, and detailed Actuator health output (`SPRING_PROFILES_ACTIVE=dev`).

## Endpoints

- Health: `http://localhost:8080/actuator/health`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
