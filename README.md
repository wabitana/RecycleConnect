# RecycleConnect — Recyclable Material Matching Platform

RecycleConnect is a full-stack web-based recyclable material matching and trading marketplace engineered with **React + TypeScript + Vite + Tailwind CSS**, a **Java 21 Jakarta Servlet** backend deployable to **Apache Tomcat 10.1+**, and **Neon PostgreSQL**.

Designed initially for Ethiopia (`ETB` default currency with multi-currency extensibility), the platform connects Material Owners, Individual Collectors, Recycling Companies, and Administrators through verified workflows, concurrency-safe inventory reservations, internal messaging, and audit logging.

---

## Key Features

- **4 Role-Based Portals & Circular Ecosystem Workspaces (`100+` features)**:
  - **Public Marketplace & Market Hub**: Browse materials with hub quick-filters, grid/table views, `ETB`/`USD`/`EUR` price previews, side-by-side comparison, live Commodity Spot Price Index, Reverse RFQ Wanted Board, Sustainability Eco-Points Leaderboard, and CO₂/Water/Energy Impact Calculator.
  - **Material Owner**: Publish/manage/clone recyclable listings, Digital Resource Passports, multiple image uploads, counter-offer price/volume negotiations, incoming request lifecycle, manifest sign-offs, recurring pickup schedules, ESG certificates, and CSV exports.
  - **Individual Collector**: AI Smart Matchmaker, watchlist & persistent saved search alerts, wanted tenders, counter-offers, manifest GPS/handoff checklists, verified post-completion trust reviews, Eco-Points rewards, and CSV exports.
  - **Recycling Company**: Organization profile & verification workflow (`PENDING -> UNDER_REVIEW -> VERIFIED`), Reverse RFQ wanted tenders & offer acceptance, multi-branch MRF directory, vehicle fleet dispatch, weighbridge gross/tare/net tickets, outbound ERP webhooks, and ESG carbon tracking.
  - **Administrator**: Real-time database dashboard & charts, user activation/suspension, company verification & document review, listing moderation & featured placements, spot price benchmark management, E-Manifest audit verification, review moderation, support helpdesk, audit logs, system settings, and announcements.
- **Concurrency-Safe Material Reservation**:
  - Uses PostgreSQL `SELECT ... FOR UPDATE` row-level locking inside database transactions to prevent concurrent requests from over-allocating available quantities.
  - Atomic quantity reservation on acceptance and quantity restoration on cancellation.
- **Security**:
  - BCrypt password hashing (`jbcrypt`).
  - Session-based authentication (`HttpOnly`, `SameSite=Lax`, configurable `Secure` flag) — no session tokens in `localStorage`.
  - Session-bound CSRF token (`XSRF-TOKEN` cookie + `X-CSRF-Token` header).
  - IP sliding-window rate limiting on auth endpoints.
  - Parameterized `PreparedStatement` queries throughout.
  - Restricted CORS and security response headers.
  - Controlled local file storage with private access control for company verification documents.

---

## Technology Stack

| Layer | Technology |
| --- | --- |
| **Frontend** | React 18, TypeScript, Vite, Tailwind CSS, React Router v6, Axios, React Hook Form, Zod, Lucide React |
| **Backend** | Java 21, Jakarta Servlet 6.0 (Apache Tomcat 10.1+), Maven WAR, HikariCP, PostgreSQL JDBC, jBCrypt, Jackson, Jakarta Validation, SLF4J + Logback |
| **Database** | Neon PostgreSQL (SSL JDBC) with ordered SQL migrations |
| **Testing** | JUnit 5, Mockito, H2 (PostgreSQL mode) JDBC concurrency/integration tests, Vitest, React Testing Library |

---

## Project Structure

```text
RecycleConnect/
├── backend/
│   ├── pom.xml
│   ├── mvnw.cmd
│   ├── .env.example
│   └── src/
│       ├── main/
│       │   ├── java/com/recycleconnect/
│       │   │   ├── config/        # AppConfig, DataSourceProvider, DatabaseMigrator, ServiceRegistry
│       │   │   ├── controllers/   # Jakarta Servlets (/api/*)
│       │   │   ├── dto/           # Request/Response DTOs
│       │   │   ├── enums/         # Controlled domain & state-machine enums
│       │   │   ├── exceptions/    # Centralized HTTP exceptions
│       │   │   ├── filters/       # CORS, SecurityHeaders, RateLimit, Auth, CSRF
│       │   │   ├── models/        # Domain models
│       │   │   ├── repositories/  # Pure JDBC PreparedStatement repositories
│       │   │   ├── services/      # Transactional business logic
│       │   │   ├── utils/         # BCrypt, JSON, CSRF, RateLimiter, FileStorage
│       │   │   └── validators/    # Server-side validation
│       │   ├── resources/
│       │   │   ├── logback.xml
│       │   │   └── db/migrations/ # V1__initial_schema.sql, V2__seed_categories_and_settings.sql
│       │   └── webapp/WEB-INF/web.xml
│       └── test/java/com/recycleconnect/
│           ├── dev/LocalTomcatLauncher.java
│           ├── TestDatabaseHelper.java
│           ├── RecycleConnectIntegrationTest.java
│           └── ServletFilterMockitoTest.java
├── frontend/
│   ├── package.json
│   ├── .env.example
│   └── src/
│       ├── api/           # Axios client + typed API modules
│       ├── components/    # Layout, MaterialCard, ProtectedRoute, UI primitives
│       ├── context/       # AuthContext, ToastContext
│       ├── pages/         # Public, Owner, Collector, Company, Admin, Shared pages
│       ├── test/          # Vitest + React Testing Library tests
│       └── types/         # TypeScript domain contracts
├── database/
│   ├── schema.sql
│   ├── migrations/
│   └── seed.sql
├── docs/
│   ├── system-architecture.md
│   ├── database-design.md
│   ├── api-documentation.md
│   ├── user-roles-and-permissions.md
│   ├── business-workflows.md
│   └── testing-guide.md
└── postman/
    └── RecycleConnect.postman_collection.json
```

---

## Prerequisites

- **Java Development Kit (JDK) 21**
- **Apache Maven 3.9+** (or use the included `backend\mvnw.cmd`)
- **Apache Tomcat 10.1+** (for WAR deployment; embedded Tomcat 10.1 is also included for local development)
- **Node.js 20+** and **npm 10+**
- **Neon PostgreSQL** database (or local PostgreSQL 15+)

---

## Neon PostgreSQL Configuration

1. Create a database named `recycleconnect` in your **Neon Console**.
2. Copy the connection details from Neon and configure `backend/.env` (from `backend/.env.example`):

```env
DB_URL=jdbc:postgresql://<your-neon-endpoint>.neon.tech/recycleconnect?sslmode=require
DB_USERNAME=<your_neon_role>
DB_PASSWORD=<your_neon_password>
FRONTEND_ORIGIN=http://localhost:5173
SESSION_COOKIE_SECURE=false
UPLOAD_DIRECTORY=./uploads
APP_ENV=development
```

3. **Optional Safe Bootstrap Admin**: Set `ADMIN_BOOTSTRAP_EMAIL` and `ADMIN_BOOTSTRAP_PASSWORD` in your environment before startup. The backend provisions the administrator account safely via BCrypt only if no account with that email exists. Never hardcode admin passwords in source files.
4. **Optional Development Demo Data**: Set `APP_ENV=development` and `SEED_DEMO_DATA=true` (and optionally `DEMO_ACCOUNT_PASSWORD`) to seed sample Ethiopian demo listings and accounts (`owner.demo@recycleconnect.et`, `collector.demo@recycleconnect.et`, `company.demo@recycleconnect.et`) on an empty database.

---

## Database Migrations

Migrations execute automatically on application startup via `DatabaseMigrator`, tracked in the `schema_migrations` table:
- `V1__initial_schema.sql` — Creates all 19 tables, foreign keys, check constraints, and indexes.
- `V2__seed_categories_and_settings.sql` — Seeds the 4 roles, 9 initial material categories, and default system settings (`ETB`, `Ethiopia`).

You can also apply `database/schema.sql` and `database/migrations/V2__seed_categories_and_settings.sql` manually in the Neon SQL Editor or via `psql`.

---

## Installation & Running Locally

### Option A: Docker Compose (Recommended Full-Stack Containerized Run)

Runs **PostgreSQL 16**, **Apache Tomcat 10.1 (`recycleconnect.war`)**, and **Nginx + React Frontend** together with one command:

```powershell
docker compose up -d --build
```

- **Frontend UI**: `http://localhost:5173`
- **Backend API Health**: `http://localhost:8082/api/health` (or `http://localhost:5173/api/health` via Nginx proxy)
- **PostgreSQL**: `localhost:5433` (database `recycleconnect`, mapped from container `5432` to avoid conflicts with local Postgres)

To connect the containerized backend + frontend directly to **Neon PostgreSQL** instead of the local Postgres container:

```powershell
# Export or place DB_URL, DB_USERNAME, DB_PASSWORD in a root .env file
docker compose -f docker-compose.yml -f docker-compose.neon.yml up -d --build backend frontend
```

To stop and remove containers:

```powershell
docker compose down
```

### Option B: Manual Local Setup

#### 1. Backend (Embedded Tomcat 10.1 Dev Mode)

```powershell
cd backend
copy .env.example .env   # Fill in your Neon DB_URL, DB_USERNAME, DB_PASSWORD
.\mvnw.cmd -Plocal-tomcat test-compile exec:java "-Dexec.classpathScope=test" "-Dexec.mainClass=com.recycleconnect.dev.LocalTomcatLauncher"
```

Verify health endpoint: `GET http://localhost:8080/api/health`

### 2. Backend (Deployable WAR for Apache Tomcat 10.1+)

```powershell
cd backend
.\mvnw.cmd clean package
```

Deploy `backend/target/recycleconnect.war` to `$CATALINA_HOME/webapps/ROOT.war` (for root `/api/*` context) and configure environment variables (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `FRONTEND_ORIGIN`, `UPLOAD_DIRECTORY`, `SESSION_COOKIE_SECURE`) in `$CATALINA_HOME/bin/setenv.sh` (or `setenv.bat`).

### 3. Frontend

```powershell
cd frontend
copy .env.example .env
npm install
npm run dev
```

Open `http://localhost:5173`. In Vite dev mode, `/api/*` proxies automatically to `http://localhost:8080`.

---

## Running Tests

### Backend Tests (JUnit 5 + Mockito + H2 PostgreSQL-mode JDBC Integration)

```powershell
cd backend
.\mvnw.cmd test
```

### Frontend Tests (Vitest + React Testing Library) & Production Build

```powershell
cd frontend
npm test
npm run build
```

---

## CI/CD Pipelines (GitHub Actions)

Workflows in `.github/workflows/`:

- **`ci.yml` (`RecycleConnect CI`)**: Runs on pushes to `main`/`develop` and pull requests to `main`.
  - **Backend**: Runs JUnit 5 + Mockito tests (`mvn -B test`), packages `recycleconnect.war`, and uploads test reports & WAR artifacts.
  - **PostgreSQL 16**: Spins up a live `postgres:16-alpine` service container and executes `database/schema.sql` and `database/migrations/V2__seed_categories_and_settings.sql`.
  - **Frontend**: Runs Vitest + React Testing Library (`npm test`) and `tsc -b && vite build`.
  - **Docker**: Validates `docker-compose.yml` & `docker-compose.neon.yml` and builds both Docker images.
- **`cd.yml` (`RecycleConnect CD`)**: Runs on pushes to `main` (and manual dispatch).
  - Builds and pushes `recycleconnect-backend` and `recycleconnect-frontend` images to GitHub Container Registry (`ghcr.io`) using `GITHUB_TOKEN`.
  - Optionally applies Neon migrations when `NEON_DATABASE_URL` secret is configured.
  - Optionally deploys `docker-compose.prod.yml` via SSH (`DEPLOY_HOST`, `DEPLOY_USER`, `DEPLOY_SSH_KEY`) or `DEPLOY_WEBHOOK_URL` secret.

---

## Documentation Index

- [System Architecture](docs/system-architecture.md)
- [Database Design](docs/database-design.md)
- [API Documentation](docs/api-documentation.md)
- [User Roles and Permissions](docs/user-roles-and-permissions.md)
- [Business Workflows](docs/business-workflows.md)
- [Testing Guide](docs/testing-guide.md)
- [Postman Collection](postman/RecycleConnect.postman_collection.json)

## **Group Members**

**Name**

- Webi Tena
- Abinet Tsegaye
