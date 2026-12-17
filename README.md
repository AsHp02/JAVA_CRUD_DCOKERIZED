# Employee Management System (EMS)

A full-stack **Spring Boot** CRUD application for managing employee records, departments, and compensation. It provides both a **server-rendered Thymeleaf web UI** and a **RESTful JSON API**, runs out of the box with an in-memory **H2** database, and ships with a **multi-stage Dockerfile** and **Docker Compose** setup backed by **MySQL 8.4**.

---

## Features

- **Web Dashboard & Directory (`/employees`)**
  - Live summary cards for **Total Employees**, **Departments** (case-insensitive distinct count), **Total Payroll**, and **Average Salary**.
  - Search and filter employees by **name**, **email**, or **department** (`?q=...`).
  - Create, edit, and delete employees via clean, responsive forms with inline validation feedback and flash notifications.
- **REST API (`/api/employees`)**
  - Complete CRUD endpoints returning JSON DTOs (`EmployeeResponse`) and `Location` headers on creation.
  - Centralized REST exception handling (`GlobalExceptionHandler`) returning consistent `ApiErrorResponse` payloads for validation errors (`400`), missing resources (`404`), duplicate emails (`409`), and unexpected/database errors (`500`).
- **Validation & Data Integrity**
  - Jakarta Bean Validation on all inputs (`name`, `email`, `department`, `salary`).
  - Automatic whitespace trimming on `name` and `department`, and lowercase normalization on `email`.
  - Case-insensitive unique email enforcement across both create and update operations.
- **Flexible Database Profiles & Docker Support**
  - **`h2` profile (default):** Zero-config in-memory H2 database with `/h2-console` enabled.
  - **`mysql` profile:** Connects to MySQL 8.4 via environment-configurable JDBC settings.
  - **Containerized:** Multi-stage `Dockerfile` (Eclipse Temurin JDK 21 build -> non-root JRE 21 runtime) and `compose.yaml` with MySQL healthchecks and persistent storage.

---

## Tech Stack

| Layer | Technology |
| :--- | :--- |
| **Language** | Java 21 |
| **Framework** | Spring Boot 4.2.0 (Web MVC, Data JPA, Validation) |
| **View Engine** | Thymeleaf + custom CSS |
| **Databases** | MySQL 8.4 (`mysql` profile), H2 in-memory (`h2` default & tests) |
| **Build Tool** | Maven (`./mvnw` wrapper included) |
| **Testing** | JUnit 5, Spring Boot Test, MockMvc, Mockito |
| **Containers** | Docker & Docker Compose |

---

## Project Structure

```text
.
├── .env.example                 # Template for Docker Compose / MySQL credentials
├── compose.yaml                 # MySQL 8.4 + Spring Boot app orchestration
├── Dockerfile                   # Multi-stage build (Temurin 21 JDK -> non-root JRE)
├── pom.xml                      # Maven dependencies and build configuration
├── mvnw / mvnw.cmd              # Maven Wrapper scripts
└── src
    ├── main
    │   ├── java/com/ems
    │   │   ├── EmployeeManagementSystemApplication.java
    │   │   ├── controller
    │   │   │   ├── EmployeeRestController.java    # JSON REST API (/api/employees)
    │   │   │   └── EmployeeWebController.java     # Thymeleaf MVC routes (/employees)
    │   │   ├── dto
    │   │   │   ├── ApiErrorResponse.java          # Standard REST error payload
    │   │   │   ├── EmployeeRequest.java           # Validated input DTO
    │   │   │   └── EmployeeResponse.java          # Output DTO
    │   │   ├── entity
    │   │   │   └── Employee.java                  # JPA entity mapped to `employees`
    │   │   ├── exception
    │   │   │   ├── DuplicateEmailException.java
    │   │   │   ├── EmployeeNotFoundException.java
    │   │   │   └── GlobalExceptionHandler.java    # @RestControllerAdvice for REST API
    │   │   ├── repository
    │   │   │   └── EmployeeRepository.java        # Spring Data JPA repository
    │   │   └── service
    │   │       ├── EmployeeService.java
    │   │       └── EmployeeServiceImpl.java       # Business logic & normalization
    │   └── resources
    │       ├── application.properties             # Common config (defaults to `h2` profile)
    │       ├── application-h2.properties          # In-memory H2 + H2 Console settings
    │       ├── application-mysql.properties       # MySQL connection & JPA settings
    │       ├── static/css/styles.css              # Web UI styling
    │       └── templates/employees
    │           ├── list.html                      # Employee directory & stats view
    │           └── form.html                      # Create / Edit employee form
    └── test
        ├── java/com/ems
        │   ├── EmployeeManagementSystemApplicationTests.java
        │   ├── controller
        │   │   ├── EmployeeRestControllerIntegrationTest.java
        │   │   └── EmployeeWebControllerIntegrationTest.java
        │   └── service
        │       └── EmployeeServiceImplTest.java
        └── resources/application.properties       # Isolated H2 test config
```

---

## Getting Started

### Option 1: Run with Docker Compose (MySQL 8.4 + App)

1. **Create a `.env` file** from `.env.example` (`.env` is gitignored):

   ```bash
   cp .env.example .env
   ```

   Update `.env` with your preferred credentials:

   ```dotenv
   DB_USERNAME=ems_app
   DB_PASSWORD=change_me_app_password
   MYSQL_ROOT_PASSWORD=change_me_root_password
   ```

2. **Build and start the stack:**

   ```bash
   docker compose up --build
   ```

   Docker Compose waits until `ems-mysql` passes its healthcheck before starting `ems-app` with `SPRING_PROFILES_ACTIVE=mysql`.

3. **Access the application:**
   - **Web UI:** [http://localhost:8080/employees](http://localhost:8080/employees)
   - **REST API:** [http://localhost:8080/api/employees](http://localhost:8080/api/employees)
   - **MySQL:** `localhost:3306` (database: `ems_db`)

4. **Stop the stack:**

   ```bash
   docker compose down
   ```

   To also delete the persisted `mysql_data` volume:

   ```bash
   docker compose down -v
   ```

---

### Option 2: Run Locally with Maven (H2 In-Memory — Default)

Requires **Java 21**. No external database setup is needed because `spring.profiles.default=h2` is configured in `application.properties`:

```bash
./mvnw spring-boot:run
```

- **Web UI:** [http://localhost:8080/employees](http://localhost:8080/employees)
- **REST API:** [http://localhost:8080/api/employees](http://localhost:8080/api/employees)
- **H2 Console:** [http://localhost:8080/h2-console](http://localhost:8080/h2-console)
  - **JDBC URL:** `jdbc:h2:mem:ems_db`
  - **Username:** `sa`
  - **Password:** *(leave blank)*

---

### Option 3: Run Locally Against an Existing MySQL Instance

Make sure a MySQL database named `ems_db` is running on `localhost:3306` (or override `DB_URL`), then activate the `mysql` profile:

```bash
DB_USERNAME=ems_app DB_PASSWORD=your_password \
  ./mvnw spring-boot:run -Dspring-boot.run.profiles=mysql
```

---

## Configuration & Environment Variables

| Variable | Description | Default |
| :--- | :--- | :--- |
| `SPRING_PROFILES_ACTIVE` | Active Spring profile (`h2` or `mysql`) | `h2` (via `spring.profiles.default`) |
| `DB_URL` | MySQL JDBC connection URL (`mysql` profile) | `jdbc:mysql://localhost:3306/ems_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC` *(in `compose.yaml`, host is `mysql:3306`)* |
| `DB_USERNAME` | MySQL database user | `ems_app` |
| `DB_PASSWORD` | MySQL user password | `YourStrongPassword` |
| `MYSQL_ROOT_PASSWORD` | MySQL root password (Docker Compose only) | `RootStrongPassword` |

---

## Web UI Routes

| Method | Path | Description |
| :--- | :--- | :--- |
| `GET` | `/` | Redirects to `/employees` |
| `GET` | `/employees` | Lists employees, displays summary stats, and supports `?q=` search |
| `GET` | `/employees/new` | Renders the create employee form |
| `POST` | `/employees` | Validates and creates a new employee |
| `GET` | `/employees/{id}/edit` | Renders the edit form for an existing employee |
| `POST` | `/employees/{id}` | Validates and updates an existing employee |
| `POST` | `/employees/{id}/delete` | Deletes an employee and redirects to `/employees` |

---

## REST API Reference

Base path: `/api/employees`

| Method | Endpoint | Description | Success Status |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/employees` | List all employees (ordered by `id` ascending) | `200 OK` |
| `GET` | `/api/employees/{id}` | Get a single employee by ID | `200 OK` |
| `POST` | `/api/employees` | Create a new employee | `201 Created` (`Location` header set) |
| `PUT` | `/api/employees/{id}` | Update an existing employee | `200 OK` |
| `DELETE` | `/api/employees/{id}` | Delete an employee by ID | `204 No Content` |

### Validation Rules (`EmployeeRequest`)

| Field | Rules |
| :--- | :--- |
| `name` | Required (`@NotBlank`), max 100 characters |
| `email` | Required (`@NotBlank`), valid email format, max 150 characters, unique (case-insensitive) |
| `department` | Required (`@NotBlank`), max 100 characters |
| `salary` | Required (`@NotNull`), `>= 0.00`, up to 8 integer digits and 2 decimal places |

### Example Requests & Outputs

#### Create Employee (`POST /api/employees`)

**Request:**

```bash
curl -i -X POST http://localhost:8080/api/employees \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Priya Sharma",
    "email": "Priya.Sharma@example.com",
    "department": "Engineering",
    "salary": 95000.00
  }'
```

**Response (`201 Created`):**

```http
HTTP/1.1 201 Created
Location: http://localhost:8080/api/employees/1
Content-Type: application/json
```

```json
{
  "id": 1,
  "name": "Priya Sharma",
  "email": "priya.sharma@example.com",
  "department": "Engineering",
  "salary": 95000.00,
  "createdAt": "2026-12-18T02:00:00.123456"
}
```

#### Validation Error (`400 Bad Request`)

```json
{
  "timestamp": "2026-12-18T02:01:10.451230",
  "status": 400,
  "error": "Bad Request",
  "message": "Request validation failed",
  "path": "/api/employees",
  "validationErrors": {
    "name": "Name is required",
    "email": "Please provide a valid email address",
    "department": "Department is required",
    "salary": "Salary must not be negative"
  }
}
```

#### Employee Not Found (`404 Not Found`)

```json
{
  "timestamp": "2026-12-18T02:01:45.102340",
  "status": 404,
  "error": "Not Found",
  "message": "Employee not found with id: 99",
  "path": "/api/employees/99"
}
```

#### Duplicate Email (`409 Conflict`)

```json
{
  "timestamp": "2026-12-18T02:02:03.789012",
  "status": 409,
  "error": "Conflict",
  "message": "An employee with email 'priya.sharma@example.com' already exists",
  "path": "/api/employees"
}
```

---

## Running Tests

The project includes unit tests (`EmployeeServiceImplTest`) and MockMvc integration tests (`EmployeeRestControllerIntegrationTest`, `EmployeeWebControllerIntegrationTest`, `EmployeeManagementSystemApplicationTests`) configured against an isolated in-memory H2 test database (`src/test/resources/application.properties`):

```bash
./mvnw test
```
