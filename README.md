# SoundLight

Spring Boot backend for Elker’s equipment rental project. It uses PostgreSQL and Flyway to manage the equipment catalog schema.

## Run locally

You need JDK 21, IntelliJ IDEA, and Docker Desktop.

1. Start Docker Desktop. If you don’t have a `.env` file yet, copy `.env.example` to `.env`. Set `DB_USER=elker` and choose a local value for `DB_PASSWORD`.
2. From the project folder, start PostgreSQL and check that `db` is running.

   ```powershell
   docker compose up -d
   docker compose ps
   ```

3. In IntelliJ, open **Run → Edit Configurations**. In the `WebApplication` run configuration, select `.env` in **Environment variables** and run `lv.elker.web.WebApplication`.

The app listens on port `8080`. Flyway creates the `categories` and `equipment` tables on startup.
