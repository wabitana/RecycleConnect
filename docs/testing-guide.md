# Testing Guide

## Backend Automated Tests

Run all JUnit 5 + Mockito + JDBC integration tests:

```powershell
cd backend
.\mvnw.cmd test
```

### What Is Verified
- **`RecycleConnectIntegrationTest`** (runs real V1/V2 SQL migrations on H2 in `MODE=PostgreSQL`):
  - Registration, BCrypt password hashing verification, admin self-registration rejection, duplicate email rejection, login & password reset.
  - Role-based authorization & ownership enforcement on material CRUD and multi-image uploads.
  - Complete end-to-end request lifecycle (`PENDING -> ACCEPTED -> READY_FOR_COLLECTION -> COMPLETED`), state-machine violation rejections, notification creation, transaction records, and admin dashboard database aggregations.
  - Concurrent multi-threaded request acceptance (`ExecutorService` + `CountDownLatch`) verifying `SELECT ... FOR UPDATE` prevents over-allocation, plus atomic quantity restoration on cancellation.
  - Unverified company request blocking, private verification document access control, admin approval, and audit logging.
  - Participant-only messaging authorization.
- **`ServletFilterMockitoTest`** (JUnit 5 + Mockito):
  - `HealthServlet` JSON response (`200`, `database: CONNECTED`).
  - `AuthenticationFilter` blocking unauthenticated requests (`401`) and non-admin access to `/api/admin/*` (`403`).
  - `CsrfFilter` rejecting authenticated state-changing requests lacking a valid CSRF token (`403`).

## Frontend Automated Tests

Run Vitest + React Testing Library tests:

```powershell
cd frontend
npm test
```

Verify production TypeScript + Vite bundle:

```powershell
cd frontend
npm run build
```

## Manual API Testing with Postman

Import `postman/RecycleConnect.postman_collection.json` into Postman, configure `baseUrl` (default `http://localhost:8080/api`), and run the Health, Auth, Materials, Requests, Company, Messaging, and Admin folders. Note that Postman automatically stores cookies; copy the `csrfToken` returned by `/api/auth/login` into the `csrfToken` collection variable for state-changing requests.
