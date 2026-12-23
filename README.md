# BankCore

### Secure Digital Banking & Transaction Management System

![Java](https://img.shields.io/badge/Java-25-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1.4-brightgreen)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-18-blue)
![Tests](https://img.shields.io/badge/Automated%20Tests-96%20Passed-brightgreen)
![Security](https://img.shields.io/badge/Security-JWT-red)
![Build](https://img.shields.io/badge/Build-Maven-blue)

## Overview

BankCore is a backend banking simulation designed to demonstrate
secure financial transaction processing, database consistency,
concurrency control, REST API development and automated testing.

The application supports customer authentication, bank account
management, deposits, withdrawals, fund transfers, transaction
history and administrator audit monitoring.

This project is intended for educational and portfolio purposes.
It does not process real money.

## Key Features

### Authentication and Security

- JWT-based stateless authentication using HS256
- BCrypt password hashing with strength 12
- Role-based access control for CUSTOMER and ADMIN
- Account ownership authorization
- Request validation and standardized error responses
- Environment-based credential configuration

### Banking Operations

- Savings and current account creation
- Unique account number generation
- Account balance retrieval
- Deposits and withdrawals
- Fund transfers between accounts
- Paginated transaction history
- Unique transaction reference numbers

### Transaction Reliability

- ACID transaction management
- PostgreSQL pessimistic row-level locking
- Consistent account lock ordering
- Double-spending prevention
- Concurrent idempotency protection
- Database-level balance constraints
- Transaction rollback on business-rule failures
- Transaction ledger reconciliation

### Audit and Administration

- Account creation audit records
- Successful transaction audit records
- Independent logging of rejected business transactions
- Administrator-only audit log retrieval
- Audit filtering and pagination

### Testing and DevOps

- 96 passing automated tests
- JUnit and Mockito unit testing
- MockMvc REST API security testing
- PostgreSQL integration testing
- Concurrent transaction testing
- Isolated test database
- GitHub Actions CI workflow
- Executable Spring Boot JAR packaging
- Swagger OpenAPI documentation

## Technology Stack

| Layer | Technology |
|---|---|
| Language | Java 25 |
| Backend | Spring Boot 4.1.4 |
| Security | Spring Security, JWT, BCrypt |
| Persistence | Spring Data JPA, Hibernate |
| Database | PostgreSQL 18 |
| Validation | Jakarta Bean Validation |
| API Documentation | Springdoc OpenAPI, Swagger UI |
| Testing | JUnit, Mockito, MockMvc |
| Build Tool | Maven |
| CI | GitHub Actions |
| Version Control | Git |

## System Architecture

```mermaid
flowchart TD
    A[Client / Swagger UI] --> B[Spring Security Filter Chain]
    B --> C[REST Controllers]
    C --> D[Service Layer]
    D --> E[Spring Data JPA Repositories]
    E --> F[(PostgreSQL Database)]
    B --> G[JWT Authentication]
    D --> H[Transaction Management]
    D --> I[Audit Logging]
    C --> J[Global Exception Handler]
    I --> E
    H --> E
```

## Database Design

```mermaid
erDiagram
    USERS ||--o{ ACCOUNTS : owns
    USERS ||--o{ TRANSACTIONS : initiates
    USERS o|--o{ AUDIT_LOGS : associated_with
    ACCOUNTS o|--o{ TRANSACTIONS : source
    ACCOUNTS o|--o{ TRANSACTIONS : destination

    USERS {
        bigint id PK
        varchar full_name
        varchar email UK
        varchar password_hash
        varchar role
        boolean enabled
        timestamp created_at
        timestamp updated_at
    }

    ACCOUNTS {
        bigint id PK
        bigint user_id FK
        varchar account_number UK
        decimal balance
        varchar account_type
        varchar status
        bigint version
        timestamp created_at
        timestamp updated_at
    }

    TRANSACTIONS {
        bigint id PK
        varchar reference_number UK
        bigint initiated_by FK
        bigint source_account_id FK
        bigint target_account_id FK
        decimal amount
        varchar type
        varchar status
        varchar idempotency_key
        varchar description
        timestamp created_at
    }

    AUDIT_LOGS {
        bigint id PK
        bigint user_id FK
        varchar action
        varchar details
        timestamp created_at
    }
```

## REST API Endpoints

| Method | Endpoint | Access |
|---|---|---|
| POST | /api/auth/register | Public |
| POST | /api/auth/login | Public |
| GET | /api/auth/me | Authenticated |
| POST | /api/accounts | Customer |
| GET | /api/accounts | Customer |
| GET | /api/accounts/{id} | Account owner |
| GET | /api/accounts/{id}/balance | Account owner |
| POST | /api/transactions/deposit | Customer |
| POST | /api/transactions/withdraw | Customer |
| POST | /api/transactions/transfer | Customer |
| GET | /api/accounts/{id}/transactions | Account owner |
| GET | /api/transactions/{reference} | Authorized customer |
| GET | /api/admin/audit-logs | Admin |
| GET | /api/health | Public |

All transaction mutation endpoints require an Idempotency-Key
request header.

## Concurrency and Idempotency

BankCore acquires pessimistic database locks during financial
operations to prevent conflicting balance updates.

Transfers acquire account locks in ascending account ID order
to reduce deadlock risk.

Transaction mutations also acquire a customer-level lock to
serialize requests from the same customer.

Idempotency keys are scoped to individual customers.
Identical requests return the original transaction result,
while conflicting reuse of the same key is rejected.

## Automated Test Results

| Test Suite | Tests Passed |
|---|---:|
| Authentication Service | 12 |
| Account Service | 15 |
| Transaction Service | 25 |
| Security Error Handler | 6 |
| Global Exception Handler | 8 |
| REST API Security | 14 |
| Application Context | 3 |
| PostgreSQL Integration | 13 |
| Total | 96 |

- Failures: 0
- Errors: 0
- Skipped: 0

These results describe the verified local test run.
Test pass rate is not a measure of code coverage.

## Getting Started

### Prerequisites

- Java 25
- PostgreSQL 18
- Git
- Maven Wrapper included in the repository

### Database Setup

Using a PostgreSQL administrator account, create a dedicated
database user and two databases.

```sql
CREATE USER bankcore_user WITH PASSWORD 'replace_with_password';

CREATE DATABASE bankcore OWNER bankcore_user;

CREATE DATABASE bankcore_test OWNER bankcore_user;
```

The test database must remain separate from the application
database because the test profile uses create-drop schema management.

### Environment Configuration

For Windows PowerShell:

```powershell
$securePassword = Read-Host "Database password" -AsSecureString
$env:DB_PASSWORD = [System.Net.NetworkCredential]::new("", $securePassword).Password
Remove-Variable securePassword

$keyBytes = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($keyBytes)
$env:JWT_SECRET = [Convert]::ToBase64String($keyBytes)
$rng.Dispose()
Remove-Variable keyBytes, rng
```

Do not commit database passwords or JWT signing secrets.
Generating a new signing secret invalidates existing tokens.

### Run the Application

```powershell
.\mvnw.cmd spring-boot:run
```

### Execute Automated Tests

```powershell
.\mvnw.cmd clean test
```

### Build Executable JAR

```powershell
.\mvnw.cmd clean verify
```

### Run Executable JAR

```powershell
java -jar target/bankcore-0.0.1-SNAPSHOT.jar
```

## Swagger API Documentation

Once the application is running:

- Swagger UI: http://127.0.0.1:8080/swagger-ui.html
- OpenAPI JSON: http://127.0.0.1:8080/v3/api-docs
- Application health: http://127.0.0.1:8080/api/health
- Actuator health: http://127.0.0.1:8080/actuator/health

Register or log in to obtain a JWT access token.
Use the Authorize button in Swagger UI to authenticate
protected API requests.

## Additional Verification Scripts

With the application running, execute:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File ".\scripts\auth-smoke-tests.ps1"

powershell.exe -NoProfile -ExecutionPolicy Bypass -File ".\scripts\concurrency-tests.ps1"

powershell.exe -NoProfile -ExecutionPolicy Bypass -File ".\scripts\idempotency-tests.ps1"
```

These scripts create demonstration records in the running
application database. Use them only in a development environment.

## Continuous Integration

The GitHub Actions workflow is configured to:

1. Initialize a Linux build runner.
2. Configure Java 25 and Maven caching.
3. Start an isolated PostgreSQL service.
4. Generate a temporary JWT signing secret.
5. Execute automated tests.
6. Package the executable application.
7. Upload test reports and build artifacts.

## Project Structure

```text
bankcore/
|-- .github/workflows/
|   `-- ci.yml
|-- scripts/
|-- src/
|   |-- main/
|   |   |-- java/com/bankcore/
|   |   |   |-- config/
|   |   |   |-- controller/
|   |   |   |-- dto/
|   |   |   |-- entity/
|   |   |   |-- enums/
|   |   |   |-- exception/
|   |   |   |-- repository/
|   |   |   |-- security/
|   |   |   `-- service/
|   |   `-- resources/
|   `-- test/
|       |-- java/
|       `-- resources/
|-- pom.xml
|-- mvnw
|-- mvnw.cmd
`-- README.md
```

## Limitations

- Educational banking simulation, not a production banking system.
- No real payment gateway or external banking integration.
- Customer-level locking trades parallelism for consistency.
- Audit records are not cryptographically tamper-proof.
- Failed transaction auditing is limited to handled business errors.
- No refresh token or token revocation mechanism.
- Hibernate schema updates are intended for local development.
- No production deployment or formal security certification.

## Future Improvements

- React and TypeScript banking dashboard
- Flyway database migrations
- Refresh token management
- Rate limiting and enhanced security monitoring
- Docker-based deployment
- Prometheus and Grafana observability
- Load testing and code coverage reporting

## Author

Akhil

Developed as a software engineering portfolio project focused on
Java backend development, secure APIs, database transactions,
concurrency control, automated testing and continuous integration.
