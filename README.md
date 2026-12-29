# SoundLight

SoundLight is Elker’s rental catalog for audio and lighting equipment. Guests can browse active items, check daily prices and filter the catalog by category. Customers can create an account, sign in and view their profile.

[Run locally](#run-locally) · [REST API](#rest-api) · [Tests](#tests) · [OpenAPI](docs/api.yaml) · [Roadmap](PLAN.md)

Spring Boot serves the JSON API and temporary Thymeleaf pages. Both use the same Java services. Spring Data JPA reads and writes data in PostgreSQL, and Flyway manages the [database tables](src/main/resources/db/migration).

## Run locally

The [Maven build](pom.xml) targets Java 17. Install a JDK, IntelliJ IDEA and Docker Desktop. The project includes the Maven wrapper. Run the PowerShell commands from the folder containing `pom.xml`.

### 1. Configure the database

Start Docker Desktop. If you already have a working `.env`, keep it and continue to step 2. For a new setup, copy the [example file](.env.example) once.

```powershell
if (-not (Test-Path .env)) {
    Copy-Item .env.example .env
}
```

Open `.env` and set both values. Change the example username from `soundlight` to `elker` and replace the password placeholder with your own local password.

```dotenv
DB_USER=elker
DB_PASSWORD=choose_a_local_password
```

Git ignores `.env`. Keep your password out of tracked files. If you already have a PostgreSQL volume, use the credentials that work with that database. Editing `.env` alone does not reset an existing password.

### 2. Start PostgreSQL

```powershell
docker compose up -d db
docker compose ps
```

Check that `db` shows `Up`. [Docker Compose](compose.yaml) runs PostgreSQL 17 with pgvector on `127.0.0.1:5432`. The database is called `elker`. The `web_data` volume keeps your records between restarts.

### 3. Start Spring Boot

1. Open the project in IntelliJ and let Maven load the dependencies. Under **Run → Edit Configurations**, select **WebApplication** or create an **Application** configuration with [`lv.elker.web.WebApplication`](src/main/java/lv/elker/web/WebApplication.java) as the main class.
2. Select the project’s `.env` file under **Environment variables**. IntelliJ needs these values separately because Compose only starts the database.
3. Run **WebApplication**. Wait for `Started WebApplication` in the console.
4. Open [the equipment catalog](http://localhost:8080/equipment). The app has no home page at `/`. On a fresh database, expect the message “No equipment to display.”

To stop local development, stop the application in IntelliJ and run `docker compose stop db`.

## Try it in the browser

1. Compare [the catalog page](http://localhost:8080/equipment) with [the JSON list](http://localhost:8080/api/equipment). An empty list looks like `[]`.
2. [Register a customer account](http://localhost:8080/register). Use an email and a website password. The database credentials in `.env` are only for the backend.
3. [Sign in](http://localhost:8080/login) with the registered email and password. The default destination is the catalog.
4. Open [your profile](http://localhost:8080/api/me) in the same browser. Check your `id`, `email` and `role`.
5. [Sign out](http://localhost:8080/logout) and confirm. Refresh the profile page to see `401 Unauthorized`.

## REST API

The [OpenAPI 3.0 document](docs/api.yaml) describes request fields, response formats and errors for all seven endpoints. The local base URL is `http://localhost:8080`.

| Method and path | Access | Successful response |
|---|---|---|
| `GET /api/equipment` | Public | `200` with active items. Add `?categoryId=1` to filter by category. |
| `GET /api/equipment/{id}` | Public | `200` with one active item |
| `GET /api/auth/csrf` | Public | `200` with `headerName` and `token` |
| `POST /api/auth/register` | Public + CSRF | `201` creates a customer account |
| `POST /api/auth/login` | Public + CSRF | `200` with an updated session cookie and an empty body |
| `GET /api/me` | Signed in | `200` with the current user’s ID, email and role |
| `POST /api/auth/logout` | Signed in + CSRF | `204` ends the session and clears the cookie |

### Accounts and sessions

Spring Security uses the same session for browser pages and API calls. Keep the same host throughout a session. Switching between `localhost` and `127.0.0.1` can leave the browser without the expected cookie.

1. Call `GET /api/auth/csrf` and keep the HttpOnly `JSESSIONID` cookie. Send the returned token in the header named by `headerName` (currently `X-CSRF-TOKEN`) on each API POST.
2. For registration and login, send `application/json` with `email` and `password`. Registration creates the account. Sign in separately. The browser form at `POST /login` uses `username` and `password`.
3. After login, keep the updated cookie and fetch a fresh CSRF token before the next POST. Send logout with an empty body. Fetch a new token after logout before starting another session.

Registration trims email addresses and stores them in lowercase. Passwords must contain at least 8 characters and fit within 72 UTF-8 bytes. Public registration always assigns `CUSTOMER`. Spring Security reserves `/api/admin/**` and `/admin/**` for `ADMIN` accounts.

API errors include `status` and `detail`. Check the input for `400`, credentials or session for `401`, and the CSRF token or permissions for `403`. Missing or inactive equipment returns `404`. An email already in use returns `409`.

## Tests

Start Docker Desktop. You can leave the Compose database and Spring Boot application stopped. Testcontainers creates temporary PostgreSQL databases, and Flyway creates the tables. The tests use their own [catalog data](src/test/resources/catalog.sql) and accounts. They do not need your `.env`.

| PowerShell command | What it runs |
|---|---|
| `.\mvnw.cmd test` | All tests |
| `.\mvnw.cmd clean verify` | Fresh build, full test suite and application packaging |
| `.\mvnw.cmd test "-Dtest=SessionIntegrationTest"` | Login, session expiry, logout, CSRF and role checks over local HTTP |

To run the equipment controller and account unit tests without Docker, use the following command.

```powershell
.\mvnw.cmd test "-Dtest=EquipmentControllerTest,RegistrationServiceTest,CompanyUserDetailServiceTest"
```

When adding an API route, update [docs/api.yaml](docs/api.yaml) in the same change. [OpenApiContractTest](src/test/java/lv/elker/web/OpenApiContractTest.java) checks the document and compares its HTTP methods and paths with Spring MVC. It checks the logout route separately because Spring Security handles it.

## Roadmap

The next planned feature is equipment import from CSV and Excel files. Later phases cover rental estimates, customer requests, staff review, an AI assistant and a separate React frontend. See [PLAN.md](PLAN.md) for the full sequence.
