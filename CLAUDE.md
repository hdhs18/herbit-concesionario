# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project overview

Herbit Concesionario (Maven artifact `autoconcesionario`) is a Spring Boot 3.2.5 / Java 17 server-rendered
web app for a car dealership's post-sale customer portal: vehicle registration, maintenance history,
document expiration tracking (SOAT, tecnomecánica, etc.), appointments, formal inquiries, promotions/campaigns,
and an AI chat assistant ("Herbit") powered by Google Gemini.

## Common commands

```bash
# Run locally (uses src/main/resources/application.properties, MySQL)
./mvnw spring-boot:run

# Build the jar
./mvnw clean package

# Build skipping tests (matches the Docker build)
./mvnw package -DskipTests

# Run the full test suite
./mvnw test

# Run a single test class
./mvnw test -Dtest=ClassNameTest

# Run a single test method
./mvnw test -Dtest=ClassNameTest#methodName
```

There is no `mvnw` wrapper checked in yet — if it's missing, use a system `mvn` install instead.
`src/test` currently only has `ClaudeServiceTest` (pure unit tests, no DB/network needed).

## Architecture

Classic layered Spring MVC monolith: `controller` → `service` → `repository` (Spring Data JPA) → `entity`.
Views are server-rendered Thymeleaf templates under `src/main/resources/templates`, mirroring controller
route groups (`admin/`, `citas/`, `consultas/`, `mantenimiento/`, `vehiculos/`, `novedades/`).

- **Two roles, one login**: `Usuario.rol` is a plain string, `"ADMIN"` or `"CLIENTE"` (no enum, no separate
  roles table). `SecurityConfig` locks `/admin/**` to `ROLE_ADMIN` and everything else just needs
  authentication; `/login`, `/registro`, and static assets are public. `UsuarioService` implements
  Spring Security's `UserDetailsService` directly against this field.
- **Post-login routing by role** happens in `AuthController`/`DashboardController` (`defaultSuccessUrl` is
  `/inicio`, which then branches by role) rather than via Spring Security's role-based redirect config.
- **DataInitializer** (`CommandLineRunner`) seeds a fixed admin (`admin@herbit.com` / `herbit2024`) and demo
  client (`cliente@herbit.com` / `cliente2024`) on every startup if they don't already exist — this is how
  you get a working login on a fresh database.
- **Dual datasource profiles**: default profile targets local MySQL (`application.properties`); `prod`
  profile (`application-prod.properties`, activated via `SPRING_PROFILES_ACTIVE=prod` in the Dockerfile)
  targets PostgreSQL on Render, with the JDBC URL assembled from separate `DB_HOST`/`DB_NAME` env vars rather
  than a single `DATABASE_URL` (see git history — this was a deliberate fix for JDBC URL parsing issues).
  `spring.jpa.hibernate.ddl-auto=update` in both profiles — there are no Flyway/Liquibase migrations.
- **Herbit chat assistant** (`GeminiService` + `ChatController`, REST endpoints under `/api/chat`): calls the
  Gemini `generateContent` REST API directly via `RestTemplate` (no SDK). Conversation history and the
  client's cached name/vehicle info live in the `HttpSession` (capped at the last 20 messages), not in the
  database. System prompts (personality, business rules, per-brand maintenance/warranty knowledge) are
  inlined as Java text blocks in `GeminiService` — that's the place to change the assistant's behavior or
  factual knowledge. If `gemini.api.key` is blank, both `responder()` and `responderConsulta()` degrade to
  canned fallback replies instead of failing.
- **RecordatorioScheduler** runs two cron jobs (`@EnableScheduling` on the main class): daily 8am document
  expiration reminders (at the 30/15/7/1-day marks, plus one day after expiry) and Monday 8:30am maintenance
  reminders, both dispatched through `NotificacionEmailService` (Gmail SMTP).
- **PWA shell**: `static/manifest.json` and `static/sw.js` provide an installable/offline shell for the
  client-facing pages.
- **ClaudeService demo** (`ClaudeService` + `ClaudeDemoController`, `POST /api/claude-demo`, authenticated):
  a learning example — separate from the client-facing Herbit/Gemini chat — that calls the Claude Messages
  API directly via `RestTemplate` and implements a real tool-use loop: Claude can call
  `consultar_documentos_por_vencer`, which is executed against `DocumentoVehiculoRepository`. Same
  blank-key-degrades-to-fallback pattern as `GeminiService`, via `anthropic.api.key`.

## MCP propio (tools/mcp-herbit-server)

Servidor MCP (TypeScript, stdio) que expone 3 herramientas de solo lectura sobre la base de datos de
esta misma app: `herbit_listar_citas`, `herbit_documentos_por_vencer`, `herbit_buscar_cliente`. Declarado
en `.mcp.json` en la raíz. Usa siempre un usuario de MySQL de solo `SELECT` dedicado (nunca las
credenciales de la app) — ver `tools/mcp-herbit-server/README.md`. Requiere `npm install && npm run build`
dentro de esa carpeta antes de que Claude Code pueda arrancarlo, y las variables de entorno
`HERBIT_MCP_DB_USER` / `HERBIT_MCP_DB_PASSWORD` definidas fuera del repo.

## Security note

`src/main/resources/application.properties` is tracked in git and contains a real local MySQL password in
plaintext. Only `application-local.properties` and `*.env` are gitignored. Treat any credential already in
that file as already-exposed; put new/real secrets in an untracked local override or environment variables
instead of editing that file's values directly.
