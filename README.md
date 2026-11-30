# TaskFlow

TaskFlow is a RESTful task management application built with Java and Spring Boot. It provides APIs to create, retrieve, update, delete, filter, and search tasks, with PostgreSQL persistence.

The project is being developed with an emphasis on clean architecture, maintainability, API design, automated testing, and production-ready backend engineering practices.

## Features

### Task Management
- [x] Create tasks
- [x] Retrieve all tasks
- [x] Retrieve a task by ID
- [x] Replace tasks using PUT
- [x] Partially update tasks using PATCH
- [x] Delete tasks
- [x] Allow duplicate task titles

### Task Attributes
- [x] Task title
- [x] Task description
- [x] Task status (`TODO`, `IN_PROGRESS`, `COMPLETED`)
- [x] Task priority (`NONE`, `LOW`, `MEDIUM`, `HIGH`)
- [x] Due date
- [x] Creation and last-updated timestamps

### API Features
- [x] Pagination
- [x] Sorting
- [x] Filtering by status
- [x] Filtering by priority
- [x] Case-insensitive title search
- [x] Combined filtering and searching
- [x] Request validation
- [x] Centralized exception handling
- [x] Standardized error responses

### Persistence and Testing
- [x] PostgreSQL integration
- [x] Spring Data JPA
- [x] Database schema migrations with Flyway
- [x] Repository integration tests
- [x] Service unit tests
- [x] Controller tests using MockMvc
- [x] Mapper unit tests

## Tech Stack

| Technology | Purpose |
|---|---|
| Java 21+ | Programming language |
| Spring Boot 4.1.0 | Application framework |
| Spring Web | REST API development |
| Spring Data JPA | Persistence and ORM |
| Hibernate | JPA implementation |
| PostgreSQL 16 | Relational database |
| Flyway | Database schema migrations |
| Jakarta Bean Validation | Request validation |
| Maven | Build and dependency management |
| JUnit 5 | Testing |
| Mockito | Unit testing and mocking |
| MockMvc | Controller/API testing |

## Architecture

TaskFlow follows a layered architecture:

```text
Client
  |
  v
TaskController
  |
  v
TaskService <------> TaskMapper
  |
  v
TaskRepository
  |
  v
Spring Data JPA / Hibernate
  |
  v
PostgreSQL
```

### Main layers

- **Controller:** Handles HTTP requests, request validation, and HTTP responses.
- **Service:** Contains task-management business logic and transaction boundaries.
- **Repository:** Handles database access through Spring Data JPA.
- **Entity:** Represents the persistent task model.
- **DTO:** Defines request and response structures exposed through the API.
- **Mapper:** Converts between entities and DTOs.
- **Specification:** Builds dynamic database queries for filtering and searching.
- **Exception:** Contains custom exceptions and centralized exception handling.

## Project Structure

```text
taskflow/
├── src/
│   ├── main/
│   │   ├── java/com/prashobh/taskflow/
│   │   │   ├── controller/
│   │   │   │   └── TaskController.java
│   │   │   ├── dto/
│   │   │   │   ├── ErrorResponse.java
│   │   │   │   ├── PageResponse.java
│   │   │   │   ├── TaskCreateRequest.java
│   │   │   │   ├── TaskUpdateRequest.java
│   │   │   │   ├── TaskPatchRequest.java
│   │   │   │   └── TaskResponse.java
│   │   │   ├── exception/
│   │   │   │   ├── GlobalExceptionHandler.java
│   │   │   │   └── TaskNotFoundException.java
│   │   │   ├── mapper/
│   │   │   │   └── TaskMapper.java
│   │   │   ├── model/
│   │   │   │   ├── Task.java
│   │   │   │   ├── TaskPriority.java
│   │   │   │   └── TaskStatus.java
│   │   │   ├── repository/
│   │   │   │   └── TaskRepository.java
│   │   │   ├── service/
│   │   │   │   └── TaskService.java
│   │   │   ├── specification/
│   │   │   │   └── TaskSpecification.java
│   │   │   └── TaskFlowApplication.java
│   │   └── resources/
│   │       ├── db/migration/
│   │       │   ├── V1__create_tasks_table.sql
│   │       │   └── V2__expand_task_schema.sql
│   │       └── application.properties
│   └── test/
│       ├── java/com/prashobh/taskflow/
│       │   ├── controller/
│       │   │   └── TaskControllerTest.java
│       │   ├── mapper/
│       │   │   └── TaskMapperTest.java
│       │   ├── repository/
│       │   │   └── TaskRepositoryTest.java
│       │   └── service/
│       │       └── TaskServiceTest.java
│       └── resources/
│           └── application-test.properties
├── .env.example
├── .gitignore
├── pom.xml
└── README.md
```

## Prerequisites

- Java 21 or later
- PostgreSQL 16
- Git

The project includes the Maven Wrapper, so a separate Maven installation is not required.

## Getting Started

### 1. Clone the repository

```bash
git clone https://github.com/prxshob/taskflow.git
cd taskflow
```

### 2. Create the PostgreSQL database

Create a database named `taskflow`:

```sql
CREATE DATABASE taskflow;
```

### 3. Configure the database password

The application reads the PostgreSQL password from the `DB_PASSWORD` environment variable.

Set the environment variable before starting the application.

For PowerShell:

```powershell
$env:DB_PASSWORD="your_postgresql_password"
```

For Linux/macOS:

```bash
export DB_PASSWORD="your_postgresql_password"
```

The `.env.example` file provides an example of the required environment configuration. Setting a value in a `.env` file alone does not make it available to Spring Boot; ensure the environment variable is exported or otherwise supplied to the application process.

Do not commit `.env` files or database credentials to Git.

### 4. Run the application

On Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

On Linux/macOS:

```bash
./mvnw spring-boot:run
```

Flyway automatically applies pending database migrations when the application starts. Hibernate validates the resulting schema.

The API is available at:

```text
http://localhost:8080/api/tasks
```

## API Documentation

Base URL:

```text
/api/tasks
```

### Create a task

`POST /api/tasks`

Request:

```json
{
  "title": "Learn Spring Boot",
  "description": "Build a REST API",
  "status": "TODO",
  "priority": "HIGH",
  "dueDate": "2026-12-20"
}
```

Response: `201 Created`

### Retrieve all tasks

`GET /api/tasks`

Supported query parameters:

| Parameter | Description | Default |
|---|---|---|
| `page` | Zero-based page number | `0` |
| `size` | Number of records per page | `10` |
| `sortBy` | Field used for sorting | `createdAt` |
| `direction` | `asc` or `desc` | `desc` |
| `status` | Filter by task status | None |
| `priority` | Filter by task priority | None |
| `search` | Case-insensitive title search | None |

Maximum page size: `100`.

Example with filtering and sorting:

```http
GET /api/tasks?status=TODO&priority=HIGH&page=0&size=10&sortBy=createdAt&direction=desc
```

Search example:

```http
GET /api/tasks?search=spring
```

Combined filters and search:

```http
GET /api/tasks?status=IN_PROGRESS&priority=HIGH&search=spring
```

The response includes the task content and pagination metadata:

```json
{
  "content": [],
  "page": 0,
  "size": 10,
  "totalElements": 0,
  "totalPages": 0,
  "first": true,
  "last": true
}
```

### Retrieve a task

`GET /api/tasks/{id}`

Example:

```http
GET /api/tasks/1
```

### Replace a task

`PUT /api/tasks/{id}`

PUT replaces all editable task fields.

- `title`, `status`, and `priority` are required.
- `description` and `dueDate` are nullable.
- If a nullable field is omitted or supplied as `null`, its existing value is cleared.

Request:

```json
{
  "title": "Learn Spring Boot",
  "description": "Complete the backend project",
  "status": "IN_PROGRESS",
  "priority": "HIGH",
  "dueDate": "2026-12-25"
}
```

Response: `200 OK`

### Partially update a task

`PATCH /api/tasks/{id}`

PATCH updates only the non-null fields supplied in the request. Fields that are omitted or explicitly set to `null` remain unchanged.

Update only the status:

```json
{
  "status": "COMPLETED"
}
```

Update only the title:

```json
{
  "title": "Finish Spring Boot project"
}
```

Update multiple fields:

```json
{
  "title": "Complete TaskFlow",
  "priority": "HIGH"
}
```

Response: `200 OK`

**Important:** The current PATCH implementation treats omitted and explicit `null` fields identically. To clear nullable fields such as `description` or `dueDate`, use PUT and provide the complete replacement request.

### Delete a task

`DELETE /api/tasks/{id}`

Example:

```http
DELETE /api/tasks/1
```

Response: `204 No Content`

### Error Handling

The API uses centralized exception handling and a consistent error response structure.

Example:

```json
{
  "timestamp": "2026-11-30T10:00:00Z",
  "status": 404,
  "error": "TASK_NOT_FOUND",
  "message": "Task 1 doesn't exist",
  "errors": [],
  "path": "/api/tasks/1"
}
```

Common HTTP statuses:

| Status | Meaning |
|---|---|
| `200` | Request successful |
| `201` | Resource created |
| `204` | Resource deleted |
| `400` | Invalid request or validation failure |
| `404` | Task not found |
| `500` | Unexpected server error |

## Database Migrations

Flyway manages the database schema.

Current migrations:

- `V1__create_tasks_table.sql` — creates the initial tasks table.
- `V2__expand_task_schema.sql` — introduces description, status, priority, due date, and updated timestamp fields, and removes the old completion flag.

Hibernate is configured to validate the schema rather than modify it automatically.

Applied migrations should not be edited. Changes to the database schema should be introduced through new versioned migration files.

## Testing

Run the test suite:

Windows:

```powershell
.\mvnw.cmd test
```

Linux/macOS:

```bash
./mvnw test
```

The project includes:

- Service unit tests using Mockito.
- Controller tests using MockMvc.
- Mapper unit tests.
- Repository integration tests against PostgreSQL.

Repository integration tests use the `test` Spring profile and a separate database named `taskflow_test`.

Create the test database before running the full integration test suite:

```sql
CREATE DATABASE taskflow_test;
```

Configure `DB_PASSWORD` for the test process as well.

**Latest test result:** 61 tests passed, with 0 failures and 0 errors.

## Roadmap

### Completed

- [x] PostgreSQL integration
- [x] Spring Data JPA persistence
- [x] Repository and service refactoring
- [x] Repository integration tests
- [x] Flyway database migrations
- [x] Task status and priority
- [x] Pagination and sorting
- [x] Filtering
- [x] Case-insensitive title search
- [x] Request validation and centralized exception handling
- [x] Duplicate task titles allowed
- [x] PUT and PATCH update semantics

### Planned

**Database and reliability**
- [ ] Database constraints and query indexes
- [ ] Testcontainers for PostgreSQL integration tests
- [ ] Expanded API integration test coverage
- [ ] Audit and concurrency improvements

**API and documentation**
- [ ] Standardized API response improvements
- [ ] OpenAPI / Swagger documentation

**Authentication and authorization**
- [ ] User entity and repository
- [ ] User registration
- [ ] Spring Security integration
- [ ] JWT authentication and authorization
- [ ] User-specific task ownership

**Additional features**
- [ ] Task comments and activity history
- [ ] Redis caching
- [ ] Kafka-based event publishing

**Deployment and operations**
- [ ] Docker and Docker Compose
- [ ] Actuator, health checks, and metrics
- [ ] Production configuration and logging
- [ ] GitHub Actions CI/CD
- [ ] Cloud deployment

## Author

Prashobh C P
