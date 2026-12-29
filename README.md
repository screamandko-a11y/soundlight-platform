# SoundLight

Elker’s equipment rental project. Spring Boot serves the equipment catalog, registration, and sign-in. PostgreSQL stores equipment and accounts, and Flyway manages database changes.

## Run locally

The Maven build targets Java 17. These setup steps use IntelliJ IDEA and Docker Desktop.

1. Start Docker Desktop. If `.env` is missing, copy `.env.example` to `.env`. Set `DB_USER=elker` and choose a local value for `DB_PASSWORD`.
2. From the project folder, start PostgreSQL and check that `db` is running.

   ```powershell
   docker compose up -d
   docker compose ps
   ```

3. In IntelliJ, open **Run → Edit Configurations**. In the `WebApplication` run configuration, select `.env` in **Environment variables** and run `lv.elker.web.WebApplication`.

## Browser pages

Open `http://localhost:8080` with one of these paths.

- `/equipment` shows the public catalog.
- `/register` creates a customer account.
- `/login` accepts the email and password used at registration.
- `/logout` opens the sign-out confirmation page.

## Equipment API

The [OpenAPI document](docs/api.yaml) covers all seven equipment and account endpoints, including request fields, response examples and error codes.

- `GET /api/equipment` lists active equipment as JSON.
- `GET /api/equipment?categoryId=1` lists active equipment in category `1`.
- `GET /api/equipment/{id}` returns one active item. A missing or inactive item returns `404`.

## Accounts and sessions

The browser pages and API share a Spring Security session. Use one host throughout a session. The browser sends the HttpOnly `JSESSIONID` cookie automatically on same-origin requests. Keep the cookie when using an API client.

| Request | What to send | Success |
|---|---|---|
| `GET /api/auth/csrf` | No body | `200` with `headerName` and `token` |
| `POST /api/auth/register` | JSON with `email` and `password` | `201` creates a `CUSTOMER`. Sign in separately. |
| `POST /api/auth/login` | JSON with `email` and `password` | `200` with an empty body. Keep the updated session cookie. |
| `GET /api/me` | Signed-in session | `200` with `id`, `email` and `role` |
| `POST /api/auth/logout` | Signed-in session, no body | `204` ends the session and clears the cookie |

1. Call `GET /api/auth/csrf` and keep the session cookie. Send the returned token in the header named by `headerName` (currently `X-CSRF-TOKEN`) on every API POST. Set `Content-Type: application/json` when sending JSON.
2. Register if needed, then log in. Get a fresh CSRF token after login and after logout before sending another POST.
3. Use `GET /api/me` to check the session. A guest or an expired session gets `401`. API requests never redirect to the login page. The browser login form still submits `username` and `password` to `POST /login`.

Registration trims email addresses and stores them in lowercase. Passwords must have at least 8 characters and fit within 72 UTF-8 bytes. Only administrators can use `/api/admin/**` and `/admin/**`. Public signup cannot grant this role.

API errors include `status` and `detail`. Invalid input returns `400`, incorrect credentials return `401`, and missing or invalid CSRF tokens and insufficient permissions return `403`. Missing equipment returns `404`. A duplicate email returns `409`. Unexpected controller errors return `500` with a generic message.

## Tests and roadmap

Start Docker Desktop and run `.\mvnw.cmd test` in PowerShell. Testcontainers starts temporary PostgreSQL databases for catalog, account and session tests. Flyway creates the tables and the catalog tests load sample equipment from `src/test/resources/catalog.sql`. The session tests use a local HTTP server on a random port and a test-only admin account. You can leave the Compose database stopped. The tests do not need your `.env` file.

Run `.\mvnw.cmd clean verify` for a fresh build and the full test suite. `OpenApiContractTest` checks the structure and internal references in [docs/api.yaml](docs/api.yaml) and compares the documented HTTP methods and paths with the Spring MVC routes. It includes `POST /api/auth/logout` separately because Spring Security handles logout. When adding an API route, update the OpenAPI document in the same change.

To run only the equipment controller and account unit tests without Docker, use the following command.

```powershell
.\mvnw.cmd test "-Dtest=EquipmentControllerTest,RegistrationServiceTest,CompanyUserDetailServiceTest"
```

The current pages use Thymeleaf. [PLAN.md](PLAN.md) describes the move to a separate React, TypeScript, and Vite frontend that calls the Spring Boot API.
