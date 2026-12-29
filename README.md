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

Open `http://127.0.0.1:8080` with one of these paths.

- `/equipment` shows the public catalog.
- `/register` creates a customer account.
- `/login` accepts the email and password used at registration.

## Equipment API

- `GET /api/equipment` lists active equipment as JSON.
- `GET /api/equipment?categoryId=1` lists active equipment in category `1`.
- `GET /api/equipment/{id}` returns one active item. A missing or inactive item returns `404`.

## Tests and roadmap

Start Docker Desktop and run `.\mvnw.cmd test` in PowerShell. Testcontainers starts a temporary PostgreSQL database for the catalog tests. Flyway creates the tables and the tests load sample equipment from `src/test/resources/catalog.sql`. You can leave the Compose database stopped. The tests do not need your `.env` file.

To run only the controller and account tests without Docker, use the following command.

```powershell
.\mvnw.cmd test "-Dtest=EquipmentControllerTest,RegistrationServiceTest,CompanyUserDetailServiceTest"
```

The current pages use Thymeleaf. [PLAN.md](PLAN.md) describes the move to a separate React, TypeScript, and Vite frontend that calls the Spring Boot API.
