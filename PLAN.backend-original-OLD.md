# SoundLight Events — Backend development plan

Build one Spring Boot application for a separate web frontend. Visitors can choose equipment, review an estimate and send a rental request. A local AI assistant helps them choose. Staff review requests and contact customers to agree on availability, price and rental arrangements.

**First milestone:** A browser can retrieve a speaker stored in PostgreSQL through `GET /api/equipment`. It still works after restarting the application.

**How to use this file:** Put it next to `pom.xml` in the project root. Work through the phases in order. Check off each task after testing it. If you already generated a Spring project, adapt it instead of creating a second application.

## 1. Start here in IntelliJ IDEA

1. Install JDK 21, IntelliJ IDEA and Docker Desktop. DBeaver is useful for inspecting tables. Use the IntelliJ HTTP Client, Postman or a browser for API checks.
2. Open [Spring Initializr](https://start.spring.io/). Choose Maven, Java, Spring Boot 4.2.1 as shown in the project screenshot (or a compatible stable 4.2.x patch), Jar, YAML and Java 21.
3. Use group `com.elker`, artifact `soundlight-backend` and package `com.elker.soundlight`.
4. Select Spring Web, Spring Data JPA, PostgreSQL Driver, Flyway Migration and Validation. Lombok and DevTools are optional. Keep the generated test dependencies and Maven wrapper.
5. Generate and extract the ZIP. Open the folder containing `pom.xml` in IntelliJ and let Maven finish importing. Set the project SDK and Maven runner to JDK 21.
6. Open the IDE terminal in the project root. Check the tools below. With JPA and Flyway enabled, configure PostgreSQL in Phase 1 before expecting the app to start.

```powershell
java -version
.\mvnw.cmd -version
docker compose version
```

Use the same project throughout. Add Spring Security in Phase 4, mail in Phase 8 and Spring AI in Phase 9. Keep early work local until access controls are tested. The separate frontend handles pages, so Thymeleaf is unnecessary.

## 2. What belongs in the first release

| User | What they can do |
|---|---|
| Guest | Browse equipment, chat, review an estimate and submit a request without signing in. |
| Customer | Do everything a guest can do and view requests submitted while signed in to their account. |
| Staff administrator | Import price lists, view all requests and approve or reject submitted requests. |

- Guest requests stay separate even if someone later registers with the same email address.
- The only transitions are `SUBMITTED → APPROVED` and `SUBMITTED → REJECTED`. Staff handle later arrangements manually.
- **Approval means staff will follow up.** It does not reserve stock, guarantee availability or finalize a price.
- Staff receive an email for each new request. Ensure requests remain visible in the dashboard during an email outage.
- The PDF illustrates user journeys. Its products, prices, dates and venue suggestions are examples.
- Live inventory and date-based reservations belong to a future phase. Payments, pickup, returns and damage tracking are outside this first release.

## 3. Architecture and project layout

Use a modular monolith. This means one deployable application with Java packages organized by feature. PostgreSQL and Ollama run as separate processes. There is no separate Spring project for the database.

```text
Customer website and staff dashboard
                |
         HTTPS / JSON
                |
      Spring Security + REST controllers
                |
      Spring Boot business services
        |                     |
   JPA repositories      Spring AI assistant
        |                 |              |
    PostgreSQL <------ pgvector       Ollama
        |             (extension)    local models
   Pending emails
        |
   Mail worker → staff inbox
```

Create folders as you reach each feature. Suggested layout:

```text
soundlight-backend/
├── PLAN.md
├── pom.xml
├── compose.yaml
├── .env.example
├── .gitignore
└── src/
    ├── main/
    │   ├── java/com/elker/soundlight/
    │   │   ├── SoundlightBackendApplication.java
    │   │   ├── equipment/       # Products, categories, spreadsheet import
    │   │   ├── account/         # Registration and customer profile
    │   │   ├── security/        # Access rules and sign-in
    │   │   ├── rental/          # Estimates, requests and staff decisions
    │   │   ├── notification/    # Email delivery and retries
    │   │   └── assistant/       # Document indexing, retrieval and chat
    │   └── resources/
    │       ├── application.yml
    │       └── db/migration/
    └── test/java/com/elker/soundlight/
```

For the first feature, follow this path:

| Component | Responsibility |
|---|---|
| EquipmentController | Read HTTP input and return JSON. |
| EquipmentService | Apply business rules, such as showing only active equipment. |
| EquipmentRepository | Use Spring Data JPA to read and write database records. |
| Equipment | Map a Java object to an equipment row. |
| EquipmentResponse | Define exactly which fields the frontend receives. This is a data transfer object (DTO). |

## 4. Development checklist

The estimates cover backend work only. Aim for one small, tested change per commit.

### Phase 1 — Run PostgreSQL and connect Spring (4–8 hours)

- [ ] Create `compose.yaml` for one PostgreSQL database named `soundlight`. Choose a pinned PostgreSQL image with pgvector available so it can also support Phase 10. Use a named volume for persistent data and bind the local port to localhost.
- [ ] Keep real credentials out of Git. Put placeholders in `.env.example` and ignore `.env`. Supply the database username and password to Compose and to the IntelliJ run configuration. Compose reading a file does not automatically pass its values to an app launched by IntelliJ.
- [ ] Configure the Spring datasource URL as `jdbc:postgresql://localhost:5432/soundlight` if using the default port. Use environment variables for credentials. Set `spring.jpa.hibernate.ddl-auto` to `validate` so Flyway owns schema changes.
- [ ] Run `docker compose up -d`, inspect `docker compose ps`, then launch the Spring Boot main class in IntelliJ. Connect DBeaver to the same database.

**Pass when** Spring starts, Flyway connects and DBeaver can run `SELECT current_database();` with the result `soundlight`.

### Phase 2 — Create the first tables (6–10 hours)

- [ ] Learn primary keys, foreign keys and unique constraints. One category can contain many products.
- [ ] Create `V1__create_categories.sql` and `V2__create_equipment.sql` in `src/main/resources/db/migration/`. Follow the data model below.
- [ ] Verify PostgreSQL support is present in the Flyway dependencies. Restart the app and check `flyway_schema_history`. Use a new numbered migration for later changes.
- [ ] Add a sample category and speaker in the development database only. Use SKU `SPK-001`, daily rate `49.00` and currency `EUR`.

**Pass when** both tables exist, duplicate SKUs fail and an invalid category ID is rejected.

### Phase 3 — Build the equipment catalog (10–15 hours)

- [ ] Create Category and Equipment entities, repositories, response DTOs, EquipmentService and EquipmentController. Use Java BigDecimal for prices.
- [ ] Implement list, detail and category filtering. Return 404 for missing or inactive products. Keep public routes read-only.
- [ ] Test the sample speaker through the API. Add a repository test and a controller test.

**Pass when** `GET /api/equipment` returns the speaker after restart and the category filter excludes unrelated products.

### Phase 4 — Add accounts and access control (15–25 hours)

- [ ] Add Spring Security, a users migration, registration, login, logout and a current-user endpoint. Hash passwords using a Spring Security password encoder.
- [ ] Assign CUSTOMER on public registration. Provision ADMIN separately. Never accept a role or owner ID from a public registration or rental form.
- [ ] Proposed browser setup: serve the frontend and `/api` through one HTTPS origin. Use an HttpOnly, Secure session cookie in production. Configure CSRF protection for the frontend and refresh its token after login and logout.
- [ ] Permit guest catalog access, chat, estimates and submission. Require authentication for personal history and ADMIN for all staff routes. Check request ownership on the server.

**Pass when** guests can browse, customers cannot access admin endpoints, and logging out removes access to private data.

### Phase 5 — Import Excel and CSV files (8–12 hours)

- [ ] Start with CSV using Apache Commons CSV. Then support .xlsx using Apache POI. Use one validation process for both formats.
- [ ] Suggested columns: `sku, name, category, description, daily_rate, currency, active`.
- [ ] Restrict uploads to staff. Limit file size and row count. Show invalid rows, unknown categories, duplicate SKUs and invalid rates before saving.
- [ ] Preview changes and apply an approved import in one transaction. Update matching SKUs. Keep omitted rows unchanged. Retire products by setting active to false.

**Pass when** importing the same file twice creates no duplicates, a changed price updates one product and an invalid file leaves the catalog unchanged.

### Phase 6 — Calculate estimates and submit requests (12–20 hours)

- [ ] Build pricing inside the rental module. Validate active SKUs, positive quantities, rental dates and currency. Agree on the billable-day rule before supporting multi-day totals.
- [ ] Calculate totals on the server. Show estimated prices and flag missing rates for staff review. Recheck prices on submission and ask for review if the estimate changed.
- [ ] Collect the event date, location, customer contact details, items and notes. Save the request and its items together after explicit confirmation. Store the reviewed rates and product names.
- [ ] Use a unique submission key to protect against double clicks. Return a reference number and SUBMITTED status. Link an account only when the customer is signed in.

**Pass when** two €49 speakers for one day cost €98. A later change to €55 gives a new estimate of €110 while the old request stays at €98. Double submission creates one request.

### Phase 7 — Support staff decisions and customer history (6–10 hours)

- [ ] Add staff list, detail and decision endpoints. Record who made the decision and when. Accept a decision only while the request is SUBMITTED.
- [ ] Show customers only their own signed-in requests. Test a guest submission followed by registration using the same address.
- [ ] Suggested approval message: “Our team will contact you to confirm availability and final pricing. No equipment has been reserved.”

**Pass when** two simultaneous staff decisions produce one saved outcome and a customer cannot access someone else's request by changing the ID.

### Phase 8 — Notify staff by email (4–8 hours)

- [ ] Add Spring Boot Mail. Save a pending email record in the same transaction as the request. Include a reference and a link to the protected dashboard.
- [ ] Use a scheduled worker with timeouts, limited retries and visible failure status. Start with a local test inbox.

**Pass when** a mail outage leaves the request visible and retrying sends the pending notification without creating another rental request.

### Phase 9 — Run AI locally (8–15 hours)

- [ ] Install Ollama on the intended machine. Add Spring AI's Ollama starter. For Boot 4.2.x, use a compatible Spring AI 2.1.x release. Manage versions with the Spring AI dependency BOM.
- [ ] Configure chat and embedding models separately. Chat generates answers. Embeddings represent text as numbers so related passages can be found.
- [ ] Test a small local model with a sample product list. Measure response time, memory use and whether returned SKUs and quantities are valid. Select the model based on the actual hardware.

**Pass when** the model can propose a draft for a 120-person conference and the manual rental flow still works with Ollama stopped.

### Phase 10 — Build retrieval-augmented generation (20–35 hours)

- [ ] Enable pgvector in PostgreSQL. Add the Spring AI vector store and document readers. Index approved equipment descriptions, manuals and event planning guides.
- [ ] Split documents into passages. Store the source title, page, related SKU, content version and embedding model. Keep personal contact data outside the index.
- [ ] Retrieve matching passages for each question. Ask about missing event details. Cite relevant sources and flag unsupported claims for staff.
- [ ] Validate suggested SKUs against active products. Reuse Phase 6 pricing. The assistant can draft items. Only the visitor can submit a request and only staff can approve it.
- [ ] Refresh changed descriptions after imports. Price-only updates use PostgreSQL directly. A chat model change requires retesting. An embedding model change requires rebuilding and testing a separate index before switching.

**Pass when** the assistant handles the conference, direct equipment request and wedding examples, identifies missing evidence, excludes retired products and never promises stock.

### Phase 11 — Test the complete backend (15–25 hours)

- [ ] Use JUnit for pricing and workflow rules, MockMvc for HTTP permissions and Testcontainers for database tests with PostgreSQL and pgvector.
- [ ] Run `.\mvnw.cmd clean verify` in PowerShell. Keep normal automated tests independent of a running local AI model. Run a separate local model check before release.
- [ ] Share an OpenAPI contract with the frontend developer. Test sign-in, guest checkout, estimate changes, duplicate clicks, mail failures, approvals and rejections through the frontend.

**Pass when** a clean test database can be created from migrations and the critical user journeys succeed.

### Phase 12 — Deploy and rehearse recovery (8–15 hours)

- [ ] Package the Spring application and configure production secrets, HTTPS, logs and health checks. Keep PostgreSQL and Ollama off the public internet.
- [ ] Limit login attempts, upload size and guest chat traffic. Avoid logging passwords, personal details and full chat messages.
- [ ] Back up PostgreSQL and source documents. Test restoration in a separate environment. Document how to start, stop and update the application.

**Pass when** a fresh deployment can import products, answer a question, save a request and notify staff. Verify a backup can be restored.

## 5. Proposed database model

Start with the first two tables. Add each remaining table when you reach the corresponding phase.

| Table | Important fields and relationships |
|---|---|
| categories | id, unique name, description |
| equipment | id, unique sku, category_id, name, description, daily_rate, currency, active, timestamps |
| users | id, unique email, password_hash, role, created_at |
| rental_requests | id, unique reference, unique submission_key, nullable customer_id, contact details, event location, dates, status, estimated_total, currency, decided_by, decided_at |
| rental_request_items | id, request_id, equipment_id, sku, item_name, quantity, daily_rate, billed_days, line_total |
| email_notifications | id, request_id, status, attempts, next_attempt_at, sent_at |
| knowledge_documents | id, source, version, associated SKU, last indexed time |
| Vector store | passage, source metadata, embedding vector. Use the schema expected by the Spring AI integration. |

One category has many products. One request has many items. Each item points to one product and preserves its original price. A customer can have many requests. A guest request has no customer ID.

## 6. Proposed REST endpoints

| Method and route | Access | Purpose |
|---|---|---|
| GET /api/equipment | Public | List active products and filter by category |
| GET /api/equipment/{id} | Public | Get one active product |
| POST /api/auth/register | Public | Create customer account |
| POST /api/auth/login | Public | Start a session |
| POST /api/auth/logout | Signed in | End the session |
| GET /api/me | Signed in | Get current profile |
| POST /api/estimates | Public | Calculate the current estimate |
| POST /api/requests | Public | Submit a reviewed request |
| GET /api/me/requests | Signed in | List own requests |
| GET /api/me/requests/{id} | Owner | View own request |
| POST /api/admin/imports | Admin | Validate and preview a file |
| POST /api/admin/imports/{id}/apply | Admin | Apply the reviewed import |
| GET /api/admin/requests | Admin | List requests |
| GET /api/admin/requests/{id} | Admin | Review a request |
| PATCH /api/admin/requests/{id} | Admin | Approve or reject |
| POST /api/chat | Public | Ask for advice and draft equipment choices |

## 7. Time and scope

The rough estimate is **116–198 hours** for the backend. At 15 hours per week, allow about 8–14 weeks. With a 30–50% learning buffer, allow about 10–20 weeks. Frontend development, preparing real catalog data and future inventory management are separate.

Before multi-day pricing, decide how to count rental days and whether delivery and setup are included. Before public launch, select hardware for Ollama and verify performance under concurrent requests.

For a future inventory module, separate catalog products from physical units and date-based reservations. Define the action that reserves stock and test two simultaneous attempts to reserve the final available unit.

## 8. Templates and learning resources

Use one starter. The rest are examples to study, each with its own dependency versions.

- [Spring Initializr](https://start.spring.io/) — recommended starting point for the step-by-step route.
- [Spring Boot Template](https://github.com/Shaurya01836/spring-boot-template) — alternative Java 21 and Maven starter. Its reviewed build uses Boot 4.1.0. If staying on Boot 4.1.x, pair it with Spring AI 2.0.x.
- [Spring authentication example](https://github.com/TheSmoothRere/spring-boot-boilerplate) — sessions and staff permissions. Uses Java 25, Gradle and Redis.
- [Spring PetClinic REST](https://github.com/spring-petclinic/spring-petclinic-rest) — API contracts and persistence.
- [Local RAG example](https://github.com/SaiUpadhyayula/spring-ai-rag-ollama) — Ollama and PGvector. Its older milestone dependencies should not be copied into this build.
- [REST guide](https://spring.io/guides/gs/rest-service/) and [Spring Data JPA guide](https://spring.io/guides/gs/accessing-data-jpa/) — first API and repository.
- [Database initialization](https://docs.spring.io/spring-boot/how-to/data-initialization.html) and [Testcontainers](https://docs.spring.io/spring-boot/reference/testing/testcontainers.html) — migrations and integration tests.
- [Spring Security for browser clients](https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html) and [Spring Boot Mail](https://docs.spring.io/spring-boot/reference/io/email.html).
- [Apache Commons CSV](https://commons.apache.org/proper/commons-csv/) and [Apache POI](https://poi.apache.org/components/spreadsheet/how-to.html) — spreadsheet imports.
- [Spring AI version compatibility](https://docs.spring.io/spring-ai/reference/upgrading/spring-ai-2-1.html), [Ollama chat](https://docs.spring.io/spring-ai/reference/integrations/models/ollama/chat.html), [PGvector](https://docs.spring.io/spring-ai/reference/integrations/vector-stores/pgvector.html) and [RAG tutorial](https://docs.spring.io/spring-ai/reference/tutorials/rag.html).
