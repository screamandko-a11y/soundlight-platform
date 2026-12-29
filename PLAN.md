# SoundLight Events — Full-stack development plan

> **Status:** development roadmap for the existing `screamandko-a11y/soundlight-platform` repository.  
> **Delivery strategy:** **API-first Spring Boot backend + temporary Thymeleaf UI → separate React frontend**.  
> **Target components:** frontend (React), backend (Spring Boot), database (PostgreSQL); Ollama is a separate AI service.  
> **Repository strategy:** one GitHub repository (monorepo), independent applications and processes.  
> **Important:** this plan describes the desired state, not a claim that every item is already implemented. Verify the current code before making changes.

## 0. Goals, baseline, and non-negotiable rules

SoundLight helps visitors browse audio/lighting equipment, estimate rental cost, and submit requests. Staff review requests and contact customers to confirm availability and arrangements. A local AI assistant can suggest equipment without placing orders or promising availability.

**First milestone:** a browser retrieves a speaker stored in PostgreSQL through `GET /api/equipment`; the record remains available after restarting the app.

**Current repository baseline (checked on 24 December 2026):** a Spring Boot project in the repository root with Java packages under `lv.elker.web`, PostgreSQL configured for database `elker`, Flyway migrations for categories/equipment/users, a public equipment REST endpoint, registration through REST and Thymeleaf, session-based Spring Security, and a minimal context-load test. `pom.xml` targets Java 17 while older documentation calls for JDK 21. **Re-check the repository before acting:** source code, environment, migrations, tests, and current branch are the source of truth.

### Development principles

1. **Keep the existing application.** Do not generate a second Spring Boot application or rename Java packages only because a diagram uses different names.
2. **API-first.** Permanent functionality is exposed through REST/JSON. Thymeleaf is a temporary view layer, not a source of business logic.
3. **Single business implementation.** Thymeleaf page controllers and REST controllers call the same application services.
4. **Database separation.** PostgreSQL runs as a separate process/container. Flyway migrations remain owned by the backend; the frontend never accesses PostgreSQL directly.
5. **Explicit security.** Sessions, CSRF, access roles, and record ownership are enforced on the backend, not merely in UI components.
6. **Incremental work.** Implement and test one feature at a time; prefer small pull requests. Do not implement all phases in one agent run.
7. **Protect existing data.** Never modify applied Flyway migrations, reset persistent volumes, or run destructive database operations without explicit approval.
8. **Do not remove Thymeleaf** until all required React screens and user journeys are verified.
9. **No production deployment by default.** Production secrets, data changes, and deployment actions require explicit approval.

## 1. Start here — existing project and development environment

The project already exists. **Do not recreate it with Spring Initializr.** Keep its Maven wrapper and existing Spring Boot code.

1. Install a supported JDK, IntelliJ IDEA, and Docker Desktop. DBeaver can help inspect the database.
2. The current Maven build declares Java **17**, while earlier docs say **21**. Pick a consistent Java version after verifying dependency compatibility; if moving to 21, update `pom.xml`, local JDK settings, README, and CI together. Do not casually mix build settings.
3. The current local PostgreSQL database name is **`elker`** in both `compose.yaml` and `application.properties`. Keep it consistent unless a deliberate migration is planned. The app is separate from the database container.
4. Copy `.env.example` to `.env`; configure `DB_USER` and `DB_PASSWORD`. Never commit `.env` or real credentials. Docker Compose reading `.env` does **not** automatically pass it to an app launched directly by IntelliJ.
5. Start the database and run the existing application before any structural changes. Check whether migrations have already been applied.
6. Record the baseline: successful build, known failing checks, working routes, active PostgreSQL version, and any local Ollama requirements.

```powershell
java -version
.\mvnw.cmd -version
docker compose up -d
docker compose ps
.\mvnw.cmd clean verify
```

If tests require a local database, document and then remove that dependency using isolated integration tests (for example, Testcontainers). Never claim a test passed unless it actually ran successfully.

**Pass when:** the current backend starts, connects to PostgreSQL, and serves its existing public equipment endpoint without changing existing data.

## 2. First-release product scope

| User | First-release capabilities |
|---|---|
| Guest | Browse equipment, use the assistant, review an estimate, and submit a request without signing in. |
| Customer | Do everything a guest can and view requests submitted while signed in. |
| Staff administrator | Import price lists, view all requests, and approve or reject submitted requests. |

- Guest requests stay separate even if someone later registers with the same email address.
- Allowed transitions: `SUBMITTED → APPROVED` and `SUBMITTED → REJECTED` only; staff handle subsequent arrangements manually.
- **Approval means staff will follow up.** It does not reserve stock, guarantee availability, or finalize pricing.
- Each new request produces a staff notification, but requests must remain visible if email delivery fails.
- Examples and any supplied user-journey PDF describe requirements, not guaranteed prices or stock.
- Live stock tracking, date-based reservations, payments, pickup, returns, and damage handling are outside the first release.

## 3. Architecture: now and after the React migration

### 3.1 Current / transitional system

```text
Browser
  |-- Thymeleaf pages (temporary HTML: /equipment, /register, ...)
  |       |
  |       +--> Page controllers --+
  |                               |
  +-- REST/JSON (/api/...) -------+--> Shared Spring Boot services
                                      |
                                 JPA repositories
                                      |
                                  PostgreSQL

Shared backend also uses Spring Security, Flyway, Spring AI and (later) Ollama.
```

The temporary frontend is served by Spring Boot. Page controllers should handle HTTP requests, bind validated input, and render views. They **must not** calculate rental totals, directly query repositories, or implement authorization rules themselves.

Example for one feature:

```text
EquipmentService
  |-- EquipmentController      -> GET /api/equipment -> JSON (permanent)
  +-- EquipmentPageController  -> GET /equipment     -> HTML (temporary)
```

### 3.2 Target architecture

```text
                      Single public HTTPS origin
                                |
                     Reverse proxy (e.g. Nginx)
                         /                 \
                        /                   \
                  React frontend         /api/*
                TypeScript + Vite          |
                                     Spring Boot backend
                                     REST + Security
                                    services + JPA
                                      /        \
                                     /          \
                              PostgreSQL       Ollama
                              + pgvector     (local AI)
```

**Component boundaries:**

| Component | Owns | Must not own |
|---|---|---|
| React frontend | Pages, forms, client-side navigation, view state, user experience | Pricing authority, permission decisions, database credentials |
| Spring Boot backend | REST contract, validation, authentication/authorization, rental rules, persistence, AI orchestration | React rendering details or direct DOM manipulation |
| PostgreSQL | Durable business data, constraints, indexes, transactions | HTTP endpoints or UI logic |
| Ollama | Running local models | User authorization, order decisions, system-of-record data |

Use a **modular monolith** for the backend: one deployable Java application, code organized by features as it grows. Do not introduce microservices without a concrete requirement.

### 3.3 Repository layout during development

Keep the current project layout while developing backend features:

```text
soundlight-platform/
├── src/main/java/lv/elker/web/
│   ├── controller/
│   │   ├── auth/                # REST and temporary page controllers
│   │   └── equipment/
│   ├── dto/
│   ├── repository/
│   ├── security/
│   └── service/
├── src/main/resources/
│   ├── templates/              # TEMPORARY Thymeleaf HTML
│   ├── static/                 # TEMPORARY CSS, JS, images
│   ├── db/migration/           # PERMANENT Flyway migrations
│   └── application.properties
├── src/test/
├── pom.xml
├── compose.yaml
├── PLAN.md
└── README.md
```

For new features, keep API controllers and page controllers clearly distinguishable (by package or class name). Existing code does **not** need a mass move just to match this example. In the future, Java packages may be reorganized by feature in a separate, tested refactor.

### 3.4 Target monorepo after React migration

```text
soundlight-platform/
├── frontend/                    # Independent React/Vite app
│   ├── package.json
│   ├── vite.config.ts
│   ├── src/
│   │   ├── app/
│   │   ├── pages/
│   │   ├── features/
│   │   ├── components/
│   │   └── shared/api/
│   └── public/
├── backend/                     # The EXISTING Spring Boot app, moved here
│   ├── pom.xml
│   ├── mvnw
│   ├── mvnw.cmd
│   └── src/
│       ├── main/java/lv/elker/web/
│       ├── main/resources/db/migration/
│       └── test/
├── infra/
│   └── nginx/
├── docs/
│   ├── architecture.md
│   └── api.yaml
├── compose.yaml
├── .env.example
├── .gitignore
├── PLAN.md
└── README.md
```

A monorepo does **not** mean one build or one process. React, Spring Boot, and PostgreSQL are separate components with separate runtime responsibilities. The database does not need its own Java project. Keep Flyway scripts with the backend.

### 3.5 Routing and local/production environments

During React development:

- React/Vite: `http://localhost:5173`
- Spring Boot: `http://localhost:8080`
- PostgreSQL: `localhost:5432` (bind to loopback locally)
- Ollama: `localhost:11434` (local only; if enabled)
- Use relative frontend API paths such as `/api/equipment` and Vite's `/api` development proxy to Spring Boot.

In production use one HTTPS origin: `/` serves built React assets; `/api/*` forwards to Spring Boot. Keep PostgreSQL and Ollama private. Use separate deployment units and environment configuration for frontend and backend.

### 3.6 Auth, sessions, CSRF and API contracts

- Prefer **Spring Security server-side sessions** for this browser-first application; JWT is not required for the initial release.
- For production set Secure and HttpOnly cookie attributes, choose an appropriate SameSite policy, and use HTTPS.
- Keep CSRF enabled for cookie-based authentication. Thymeleaf forms and React JSON requests need appropriate CSRF handling; React must obtain/send an appropriate token and refresh it after login/logout.
- `permitAll()` grants access but **does not disable CSRF verification**. Verify JSON registration and login flows with actual HTTP/security tests.
- Spring Security's default `formLogin()` handles form-encoded credentials; a JSON login endpoint is **not created automatically** by adding it to a route table. Implement and test the selected login contract explicitly before relying on it.
- Protect staff routes with `ADMIN` authority/role. Protect customer records with server-side ownership checks.
- Keep request/response DTOs, consistent HTTP status codes, structured error responses, and a version-controlled OpenAPI contract.

### 3.7 Removal policy for temporary Thymeleaf

**Never remove Thymeleaf as a prerequisite to building React.** Keep it while implementing React incrementally. Remove temporary page controllers, templates, static assets and Thymeleaf dependencies **only after** functional parity is verified and all relevant regression tests pass. Do not remove any server-side security or business functionality in this cleanup.

## 4. Development checklist — small, independently testable phases

The original backend milestones remain in order. **Phases 1–10 build permanent backend functionality**, with optional temporary Thymeleaf pages. **Phase 11** creates React and removes Thymeleaf only at the end. Phases 12–13 validate and deploy the full stack.

### Phase 1 — Run PostgreSQL and connect Spring (original estimate: 4–8 hours)

- [ ] Verify (rather than blindly recreate) existing `compose.yaml`, PostgreSQL image and persistent volume. Keep the database bound locally. The current repo uses database `elker`; if a rename is desired, schedule it as a separate migration.
- [ ] Keep real credentials out of Git; `.env` stays ignored. Supply credentials to Compose and to IntelliJ/local backend separately.
- [ ] Verify datasource, `spring.jpa.hibernate.ddl-auto=validate`, Flyway startup, and active PostgreSQL connectivity.
- [ ] Run `docker compose up -d`, check `docker compose ps`, inspect `flyway_schema_history`, and verify `SELECT current_database();`.

**Pass when:** the app starts, connects to the configured existing database, and persistent records survive restart without changing/deleting the volume.

### Phase 2 — Create and verify initial tables (original estimate: 6–10 hours)

- [ ] Verify the existing `V1__create_categories.sql`, `V2__create_equipment.sql`, and `V3__create_users.sql` migrations.
- [ ] Confirm primary keys, foreign keys, case-insensitive unique email handling, SKU uniqueness, price constraints, and default roles.
- [ ] **Do not edit applied migrations.** Create the next numbered migration for schema improvements.
- [ ] Add development-only sample category and speaker (SKU `SPK-001`, rate `49.00`, currency `EUR`) without polluting production data.

**Pass when:** migrations initialize a clean test database, duplicate SKUs/emails fail correctly, and invalid foreign keys are rejected.

### Phase 3 — Complete equipment catalog, API and temporary page (original estimate: 10–15 hours)

- [x] Reuse existing Category/Equipment entities, repositories, DTOs, service and REST controller where sound.
- [x] Complete `GET /api/equipment`, `GET /api/equipment/{id}` and category filtering. Return 404 for missing/inactive products. Keep public routes read-only.
- [x] Add a **temporary** `GET /equipment` Thymeleaf page controller and `templates/equipment.html`, both using the existing `EquipmentService`.
- [x] Permit public `GET /equipment` in Spring Security and use `/equipment` as the default destination after login.
- [x] Add repository, controller and security tests. Revisit pagination as the catalog grows.

**Pass when:** API and Thymeleaf show the same active speaker, the API works after restarting the application, and category filtering excludes unrelated products.

Verified on 29 December 2026 with a temporary PostgreSQL database. The packaged app returned the same catalog before and after restart. The Speakers filter returned only the active speaker (`SPK-001`).

### Phase 4 — Accounts, registration, sessions and roles (original estimate: 15–25 hours)

- [x] Reuse existing users migration, registration service, REST registration controller, Thymeleaf registration page and `UserDetailsService`.
- [x] Return the signed-in user's ID, email and role at `GET /api/me`. Return `401` for guests.
- [x] Support browser form login/logout and session-based JSON login at `POST /api/auth/login`, with `POST /api/auth/logout` to end the session.
- [x] Expose `GET /api/auth/csrf` and refresh the token after login and logout. See [README.md](README.md#accounts-and-sessions) for the request sequence.
- [ ] Record the login request format, session cookie and CSRF requirements in OpenAPI.
- [x] Keep public registration restricted to `CUSTOMER`. Ignore any role submitted by the client.
- [ ] Provision `ADMIN` accounts separately from public registration.
- [x] Verify `POST /register` with the Thymeleaf CSRF token and `POST /api/auth/register` with the session cookie and `X-CSRF-TOKEN` header.
- [x] Validate registration input and handle duplicate emails consistently with `409 Conflict` for REST and an email error on the Thymeleaf form.
- [x] Require `ADMIN` on `/api/admin/**` and `/admin/**`. Verify staff API access with a test-only endpoint.
- [ ] Require sign-in for customer history and enforce ownership when implementing rental requests.
- [x] Test registration, duplicate emails, password hashing, CSRF, login/logout, session expiry, anonymous requests and role checks.

**Pass when:** a guest can browse, users can register/login/logout, a customer cannot access ADMIN operations or another customer's data, and JSON CSRF behavior is documented and tested.

### Phase 5 — Import Excel and CSV files (original estimate: 8–12 hours)

- [ ] Begin with CSV (Apache Commons CSV) and then `.xlsx` (Apache POI); share one validation pipeline.
- [ ] Expected fields: `sku, name, category, description, daily_rate, currency, active`.
- [ ] Restrict uploads to ADMIN; enforce upload size/row limits and validate categories, SKUs and prices.
- [ ] Preview changes and apply approved imports atomically. Update matching SKUs; leave omitted items unchanged; deactivate products explicitly.
- [ ] Expose stable REST endpoints and, if useful, temporary Thymeleaf administration pages that call the same services.

**Pass when:** importing twice creates no duplicates, changing a price updates one product, and an invalid file makes no changes.

### Phase 6 — Estimates and rental request submission (original estimate: 12–20 hours)

- [ ] Implement pricing in backend rental services. Validate active SKUs, positive quantities, event dates and currency; agree on billable-day rules.
- [ ] Calculate totals on the server. Warn when prices are missing and recheck current prices before submission.
- [ ] Save request plus items in one transaction, preserving price/name snapshots at time of submission.
- [ ] Use a unique idempotency/submission key to prevent duplicate clicks; generate a reference and `SUBMITTED` status.
- [ ] Link an account only if authenticated. Guest email alone must not confer account ownership.
- [ ] Offer matching REST endpoints and temporary Thymeleaf forms for manual testing. Never trust a browser-supplied total.

**Pass when:** two €49 speakers for one day cost €98, later price changes do not alter an old request, and duplicate submissions create one request.

### Phase 7 — Staff decisions and customer history (original estimate: 6–10 hours)

- [ ] Add staff list/detail/decision REST endpoints with ADMIN authorization.
- [ ] Record who decided and when; allow only `SUBMITTED → APPROVED/REJECTED` and guard concurrent decisions.
- [ ] Show signed-in customers only their own requests; keep anonymous requests separate even after same-email registration.
- [ ] Optionally create temporary Thymeleaf admin/customer pages with no duplicated business logic.
- [ ] Clearly display that approval triggers a follow-up and does not reserve stock.

**Pass when:** simultaneous staff decisions yield one final outcome and ID tampering cannot reveal another user's request.

### Phase 8 — Staff email notifications (original estimate: 4–8 hours)

- [ ] Add mail support and persist pending notifications in the same transaction as the rental request.
- [ ] Build a worker with timeouts, retry limits and visible failures. Start with a local test inbox.
- [ ] Email only a reference and protected staff dashboard link where appropriate; avoid leaking customer-sensitive data.

**Pass when:** email outage does not lose a request and retries do not duplicate rental submissions.

### Phase 9 — Local AI using Ollama (original estimate: 8–15 hours)

- [ ] Verify dependency compatibility for current Spring Boot and Spring AI versions instead of blindly changing versions.
- [ ] Run Ollama locally; configure chat and embedding models separately.
- [ ] Add an API for draft equipment advice; a temporary Thymeleaf chat UI is optional.
- [ ] Validate model output before using any SKU, quantity or pricing data. Set timeouts and fail gracefully when Ollama is unavailable.

**Pass when:** the assistant can propose a draft for a 120-person conference and rental submission works when Ollama is offline.

### Phase 10 — Retrieval-augmented generation (original estimate: 20–35 hours)

- [ ] Enable pgvector and integrate a suitable vector store/document readers.
- [ ] Index approved equipment descriptions/manuals/guides with source, passage, version, associated SKU and embedding-model metadata.
- [ ] Keep private contact data out of the retrieval index; require evidence and identify missing details.
- [ ] Validate suggested SKUs against active inventory and reuse Phase 6 server-side pricing.
- [ ] Refresh indexed content after imports and rebuild a new index when switching embedding models.

**Pass when:** the assistant supports conference/wedding/direct-equipment examples, excludes inactive products, and never guarantees availability or pricing.

### Phase 11 — Migrate the temporary frontend to React (new phase)

**Goal:** deploy a separate React + TypeScript + Vite frontend without rewriting backend business logic.

**Step 1 — API readiness**

- [ ] Audit every Thymeleaf user journey and identify its matching REST API.
- [ ] Finish missing API endpoints and document them in OpenAPI.
- [ ] Standardize JSON validation/error responses and session/CSRF behavior.
- [ ] Add security, integration and contract tests that do not depend on Thymeleaf.

**Pass when:** backend APIs support all required screens and work without rendering HTML.

**Step 2 — Create React**

- [ ] Create a standalone `frontend/` project with React, TypeScript and Vite.
- [ ] Add routing, shared layout, typed API client, loading/error states, and a Vite `/api` proxy.
- [ ] Start by implementing the equipment catalog against existing `/api/equipment`.

**Pass when:** React displays real equipment through the current backend API without changing business logic.

**Step 3 — Move user journeys incrementally**

- [ ] Implement React registration, login/logout, current-user state, CSRF token handling and protected routes.
- [ ] Implement equipment details, filters, estimates, request submission, customer history, staff administration and chat.
- [ ] Compare each React flow with the existing Thymeleaf flow and backend tests.
- [ ] Keep temporary Thymeleaf available until replacement is verified.

**Pass when:** every required guest/customer/admin journey works in React and backend authorization is independently verified.

**Step 4 — Reorganize monorepo without breaking the build**

- [ ] Move the existing Spring Boot application from repository root to `backend/` in a dedicated, reviewable change.
- [ ] Keep Flyway migrations and Maven wrapper with backend. Preserve Java package names unless a separate refactor is justified.
- [ ] Update paths in Docker Compose, CI, README, local run instructions, build scripts and IDE settings.
- [ ] Make frontend and backend independently buildable/testable.

**Pass when:** both apps start and pass checks from their new directories; database data and migrations are unchanged.

**Step 5 — Remove Thymeleaf only after parity**

- [ ] Delete temporary page controllers, templates, unused static assets and Thymeleaf dependencies.
- [ ] Remove HTML-specific redirects and update security configuration for the React login/logout contract.
- [ ] Re-run API, security, and end-to-end regression tests.

**Pass when:** the application works fully through React, with Spring Boot as a JSON API and no required Thymeleaf views.

### Phase 12 — Test the complete application (previously Phase 11)

- [ ] Use JUnit for pricing/workflow rules, MockMvc for API access rules, and Testcontainers for PostgreSQL integration tests (including pgvector when required).
- [ ] Add frontend unit/component tests and critical browser end-to-end scenarios.
- [ ] Make CI run backend compilation/tests and frontend type-check/build/tests on pull requests.
- [ ] Keep normal automated tests independent of Ollama being available; run any real model evaluation separately.
- [ ] Verify authentication, guest checkout, estimate changes, duplicate clicks, mail failures, approvals/rejections, and API error handling through React.
- [ ] Use the OpenAPI contract to catch unintended breaking changes.

**Pass when:** a clean database initializes from migrations and all critical user journeys succeed with reproducible CI evidence.

### Phase 13 — Deploy and rehearse recovery (previously Phase 12)

- [ ] Build independent frontend and backend artifacts. Serve React and reverse-proxy `/api` through one HTTPS origin.
- [ ] Configure production secrets, Secure/HttpOnly session cookies, CSRF handling, health checks, logging and rate limits.
- [ ] Keep PostgreSQL and Ollama off the public internet; restrict DB access to backend services.
- [ ] Apply Flyway migrations safely; back up PostgreSQL and source documents, and test restore in isolation.
- [ ] Document startup, rollout, rollback and update procedures for all services.
- [ ] Confirm mail retry behavior and observable failures; avoid logging passwords, personal details or full chat messages.

**Pass when:** a clean deployment can import products, answer a question, save a request, notify staff, and restore its database from backup.

## 5. Proposed database model

Add only what the current phase requires. PostgreSQL is a distinct service, **not** a separate application repository. The backend owns Flyway migrations.

| Table | Important fields and relationships |
|---|---|
| `categories` | id, unique name, description |
| `equipment` | id, unique sku, category_id, name, description, daily_rate, currency, active, timestamps |
| `users` | id, unique email, password_hash, role, created_at |
| `rental_requests` | id, unique reference, unique submission_key, nullable customer_id, contact details, venue and dates, status, estimated_total, currency, decided_by, decided_at |
| `rental_request_items` | id, request_id, equipment_id, sku, item_name, quantity, daily_rate, billed_days, line_total |
| `email_notifications` | id, request_id, status, attempts, next_attempt_at, sent_at |
| `knowledge_documents` | id, source, version, associated SKU, last indexed time |
| Vector store | passage, source metadata, embedding vector; use the integration's supported schema |

One category has many products. One request has many items. Each item points to one product while preserving its historical price and description. A customer can have many requests; an anonymous request has no customer ID.

## 6. Proposed permanent REST API

These routes are a **target contract**, not an assertion that they all exist today. Keep route naming consistent as endpoints are implemented; reflect the actual result in OpenAPI.

| Method / route | Access | Purpose |
|---|---|---|
| `GET /api/equipment` | Public | List active products and filter by category |
| `GET /api/equipment/{id}` | Public | Get one active product |
| `POST /api/auth/register` | Public + CSRF as configured | Create customer account |
| `POST /api/auth/login` | Public + CSRF as configured | Start a session **only after implementing and testing this specific contract** |
| `POST /api/auth/logout` | Authenticated + CSRF | End a session (if custom route is chosen) |
| `GET /api/me` | Authenticated | Get current profile |
| `GET /api/auth/csrf` | Public/session policy | Provide SPA CSRF mechanism if this contract is selected |
| `POST /api/estimates` | Public | Calculate the current estimate |
| `POST /api/requests` | Public | Submit a reviewed request |
| `GET /api/me/requests` | Authenticated | List own requests |
| `GET /api/me/requests/{id}` | Owner | View own request |
| `POST /api/admin/imports` | ADMIN | Validate/preview a file |
| `POST /api/admin/imports/{id}/apply` | ADMIN | Apply a reviewed import |
| `GET /api/admin/requests` | ADMIN | List requests |
| `GET /api/admin/requests/{id}` | ADMIN | Review one request |
| `PATCH /api/admin/requests/{id}` | ADMIN | Approve or reject |
| `POST /api/chat` | Public, rate-limited | Ask for advice and draft equipment choices |

**Temporary page routes** (not part of the future API): `/equipment`, `/register`, and other Thymeleaf screens added as needed. Each temporary page uses the corresponding backend service. They are removed only in Phase 11.

## 7. Time, priorities, and work sequencing

The original estimate of **116–198 hours covered backend work only**, not the React migration, full-stack testing, deployment refinement, or catalog content preparation. Treat estimates as rough planning ranges, not completion promises. React frontend implementation is a separately estimated workstream once its screens and designs are defined.

Recommended order for the **existing** repository:

1. Verify builds, runtime, and migrations; resolve Java version/database-name documentation mismatches.
2. Add the temporary Thymeleaf equipment page without breaking existing REST API.
3. Correct security/API behavior: HTML post-login redirect, JSON registration CSRF contract, duplicate email handling, role checks and authentication tests.
4. Continue remaining backend features in the phase order above.
5. Add React only in Phase 11 and remove Thymeleaf only after tested parity.

Before multi-day pricing, decide how rental days are counted and whether setup/delivery are included. Before public launch, select hardware for Ollama and test model latency under expected concurrent usage. Future physical stock control must distinguish catalog products from individual units and test concurrent reservation attempts.

## 8. Coding-agent workflow and definition of done

AI coding agents must read `PLAN.md` and the current repository state **before** editing. If an `AGENTS.md` is present, follow its scope and security instructions as well.

For every task:

1. Identify the applicable phase and specific acceptance criteria.
2. Inspect relevant existing files/tests; do not assume paths or functionality from the plan alone.
3. Implement a focused change. Preserve unrelated code, applied migrations and data.
4. Add or update tests, including negative/security cases when applicable.
5. Execute the build and relevant checks; report the commands and actual outcomes.
6. Summarize changed files, API/schema changes, behavior, risks, and unresolved items.
7. Request review through a pull request; do not merge to the protected main branch or deploy without approval.

**Definition of done:** the feature matches its acceptance criteria; existing behavior is preserved; API and UI responsibilities remain separated; relevant tests pass; security/ownership checks are addressed; documentation is updated; and any checks not executed are explicitly identified. If tooling prevents running a check, mark the task **unverified**, not complete.

## 9. References

Use one starter, not multiple competing application skeletons. Treat example repositories as learning material, not dependency-version authority.

- [Spring Initializr](https://start.spring.io/) — reference for Spring Boot setup; **do not regenerate the existing project**.
- [Spring PetClinic REST](https://github.com/spring-petclinic/spring-petclinic-rest) — REST and persistence patterns.
- [Spring REST guide](https://spring.io/guides/gs/rest-service/) and [Spring Data JPA guide](https://spring.io/guides/gs/accessing-data-jpa/).
- [Spring Boot database initialization](https://docs.spring.io/spring-boot/how-to/data-initialization.html) and [Testcontainers](https://docs.spring.io/spring-boot/reference/testing/testcontainers.html).
- [Spring Security CSRF](https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html) and [CORS](https://docs.spring.io/spring-security/reference/servlet/integrations/cors.html).
- [Spring Boot Mail](https://docs.spring.io/spring-boot/reference/io/email.html).
- [Apache Commons CSV](https://commons.apache.org/proper/commons-csv/) and [Apache POI](https://poi.apache.org/components/spreadsheet/how-to.html).
- [Spring AI documentation](https://docs.spring.io/spring-ai/reference/), [Ollama](https://docs.spring.io/spring-ai/reference/integrations/models/ollama/chat.html), [PGvector](https://docs.spring.io/spring-ai/reference/api/vectordbs/pgvector.html).
- [React](https://react.dev/), [Vite](https://vite.dev/), [TypeScript](https://www.typescriptlang.org/) and [OpenAPI](https://www.openapis.org/).

---

**Final architecture outcome:** React frontend + Spring Boot REST backend + PostgreSQL database as separate runtime components in one monorepo, with Ollama private to the backend. Thymeleaf is a temporary UI only and is removed after proven React parity.
