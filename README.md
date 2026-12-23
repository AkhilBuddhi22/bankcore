# BankCore

### Secure Digital Banking & Transaction Management System

![Java](https://img.shields.io/badge/Java-25-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1.4-brightgreen)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-18-blue)
![Tests](https://img.shields.io/badge/Automated%20Tests-96%20Passed-brightgreen)
![Security](https://img.shields.io/badge/Security-JWT-red)
![Build](https://img.shields.io/badge/Build-Maven-blue)
![React](https://img.shields.io/badge/React-19-61DAFB)
![TypeScript](https://img.shields.io/badge/TypeScript-6-3178C6)
![Tailwind CSS](https://img.shields.io/badge/Tailwind%20CSS-4-06B6D4)
![CI](https://github.com/AkhilBuddhi22/bankcore/actions/workflows/ci.yml/badge.svg)

## Overview

BankCore is a full-stack digital banking simulation built with
Java, Spring Boot, PostgreSQL, React and TypeScript.

It demonstrates secure financial transaction processing,
database consistency, concurrency control, REST API development,
responsive user interfaces and automated testing.

The application provides dedicated customer and administrator
portals with account management, financial analytics, deposits,
withdrawals, fund transfers, transaction receipts and audit monitoring.

This project is intended for educational and portfolio purposes.
It does not process real money.

## Application Screenshots

All screenshots show fictional demonstration banking data.

### Landing Page

![BankCore Landing Page](docs/screenshots/01-landing-page.png)

### Secure Login

![BankCore Login](docs/screenshots/02-login.png)

### Customer Dashboard

![Customer Dashboard](docs/screenshots/03-customer-dashboard.png)

### Transaction Receipt

![Transaction Receipt](docs/screenshots/04-transaction-receipt.png)

### Transaction History

![Transaction History](docs/screenshots/05-transaction-history.png)

### Administrator Dashboard

![Administrator Dashboard](docs/screenshots/06-admin-dashboard.png)

### Administrator Audit Logs

![Administrator Audit Logs](docs/screenshots/07-admin-audit-logs.png)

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

### Customer Portal

- Responsive banking dashboard
- Consolidated account balance overview
- Savings and current account management
- Balance visibility toggle
- Deposit, withdrawal and transfer workflows
- Transaction review and confirmation
- Transaction receipts and paginated history
- Transaction search and filtering within the current page
- Seven-day financial activity visualization
- Automatic balance synchronization
- Request cancellation and stale response protection
- Session-scoped transaction recovery and idempotent retries

### Administrator Portal

- Dedicated role-protected administration dashboard
- Audit event statistics
- Successful and failed transaction analytics
- Audit event distribution visualization
- User ID and action-based filtering
- Paginated audit records
- Automatic audit and statistics synchronization

### Frontend Engineering

- React and TypeScript component architecture
- React Router protected routes
- Axios API integration
- In-memory JWT access token management
- Automatic logout on session expiry or rejected authentication
- Lazy-loaded financial analytics
- Responsive mobile navigation
- Native receipt dialogs and keyboard focus indicators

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
| Languages | Java 25, TypeScript 6 |
| Frontend | React 19 |
| Styling | Tailwind CSS 4 |
| Routing | React Router |
| HTTP Client | Axios |
| Data Visualization | Recharts |
| Icons | Lucide React |
| Frontend Build | Vite |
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
    U[Customer Portal] --> F[React and TypeScript]
    A[Administrator Portal] --> F
    F --> X[Axios API Client]
    X --> P[Vite Development Proxy]
    P --> S[Spring Security Filter Chain]
    S --> J[JWT Authentication and RBAC]
    S --> C[REST Controllers]
    C --> D[Service Layer]
    D --> T[ACID Transaction Management]
    D --> L[Audit Logging]
    D --> R[Spring Data JPA Repositories]
    T --> R
    L --> R
    R --> DB[(PostgreSQL 18)]
    C --> E[Global Exception Handler]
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
- Node.js 26 and npm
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

### Run the Full-Stack Application

Terminal 1 - Start the Spring Boot backend after configuring
the required environment variables:

```powershell
.\mvnw.cmd spring-boot:run
```

Terminal 2 - Install and start the React frontend:

```powershell
cd frontend
npm.cmd ci
npm.cmd run dev
```

### Application URLs

| Application | URL |
|---|---|
| Landing page | http://127.0.0.1:5173 |
| Customer dashboard | http://127.0.0.1:5173/dashboard |
| Administrator dashboard | http://127.0.0.1:5173/admin |
| Backend API | http://127.0.0.1:8080 |
| Swagger UI | http://127.0.0.1:8080/swagger-ui.html |

The frontend development server proxies API requests to the
Spring Boot backend.

New registrations receive the CUSTOMER role.
Administrator accounts require trusted administrative provisioning.

### Validate the Frontend

```powershell
cd frontend
npm.cmd audit
npm.cmd run lint
npm.cmd run build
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

The GitHub Actions workflow defines two independent jobs.

| Backend CI | Frontend CI |
|---|---|
| Java 25 setup | Node.js 26 setup |
| PostgreSQL test service | Reproducible npm installation |
| Temporary JWT secret | Dependency audit |
| Maven clean verify | ESLint validation |
| 96 automated backend tests | TypeScript and Vite build |
| JAR and test report artifacts | Frontend build artifact |

The workflow runs on pushes and pull requests targeting main,
and supports manual execution.

This pipeline provides continuous integration, not automated
production deployment.

## Project Structure

```text
bankcore/
|-- .github/workflows/
|   `-- ci.yml
|-- frontend/
|   |-- public/
|   |-- src/
|   |   |-- components/
|   |   |-- context/
|   |   |-- hooks/
|   |   |-- pages/
|   |   |-- services/
|   |   |-- types/
|   |   `-- utils/
|   |-- package.json
|   |-- package-lock.json
|   `-- vite.config.ts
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
- Frontend synchronization uses periodic polling rather than server push.
- Transaction recovery is limited to the current browser tab session.
- Transaction history search applies to the loaded page.
- Browser-side numeric calculations have precision limitations for very large balances.
- Comprehensive backend vulnerability scanning and accessibility testing remain future work.

## Future Improvements

- Automated browser end-to-end testing
- Flyway database migrations
- Refresh token management
- Rate limiting and enhanced security monitoring
- Docker-based deployment
- Prometheus and Grafana observability
- Load testing and code coverage reporting

## Author

Akhil

Developed as a software engineering portfolio project focused on
Full-stack Java and React development, secure APIs, database transactions,
concurrency control, automated testing and continuous integration.
