# System Architecture

## Architectural Overview

RecycleConnect follows a strict three-tier web architecture:

1. **Presentation Layer (React + TypeScript + Vite + Tailwind CSS)**
   - Single-Page Application communicating exclusively with `/api/*` REST endpoints via Axios (`withCredentials: true`).
   - Sends session-bound CSRF token in the `X-CSRF-Token` header on all state-changing requests.
   - Contains presentation, client-side Zod schema validation, and routing guards — never authoritative security or database logic.

2. **Application & Security Layer (Java 21 + Jakarta Servlet 6.0 on Apache Tomcat 10.1+)**
   - **Filter Chain (`WEB-INF/web.xml` order)**:
     1. `CorsFilter`: Restricts origins to `FRONTEND_ORIGIN`, enables credentials.
     2. `SecurityHeadersFilter`: Sets `X-Content-Type-Options`, `X-Frame-Options`, `Referrer-Policy`, `Cache-Control`.
     3. `RateLimitFilter`: IP sliding-window rate limiter on `/api/auth/login`, `/register`, `/forgot-password`, `/reset-password`.
     4. `AuthenticationFilter`: Resolves active `User` from `HttpSession` (`RC_SESSION`), rejects suspended accounts, blocks unauthenticated access to protected routes (`401`), and enforces `ADMIN` role on `/api/admin/*` (`403`).
     5. `CsrfFilter`: Constant-time validation of `X-CSRF-Token` against the session's `RC_CSRF_TOKEN`.
   - **Controllers (`com.recycleconnect.controllers`)**: Thin Jakarta Servlets parsing DTOs/params, checking role/auth helpers, invoking services, and returning uniform `ApiResponse<T>` JSON envelopes.
   - **Services (`com.recycleconnect.services`)**: Transactional business logic, ownership checks, state machine transitions, concurrency locking, notifications, and audit logging.
   - **Repositories (`com.recycleconnect.repositories`)**: Pure JDBC with `PreparedStatement` and explicit `Connection` transaction boundaries.

3. **Persistence Layer (Neon PostgreSQL + Local/Abstracted File Storage)**
   - Managed connection pooling via HikariCP (`DataSourceProvider`) with SSL (`sslmode=require`) for Neon.
   - Binary uploads (material photos and private company verification documents) stored via `FileStorageService` (`LocalFileStorageService` for dev; interface ready for S3/GCS cloud storage) with metadata persisted in PostgreSQL.
