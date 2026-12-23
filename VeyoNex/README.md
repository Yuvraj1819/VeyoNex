# VeyoNex — Connected Vehicle Telemetry & Hybrid Maintenance

Full-stack connected vehicle platform with:
- **`telemetry-backend`**: Spring Boot 4.1.1 (Java 21), MySQL, JPA/Hibernate, MQTT (HiveMQ), SSE, and Hybrid Maintenance (Tier 1 instant `RULE_BASED` safety alerts + Tier 2 Gemini `AI_PREDICTIVE` suggestions).
- **`telemetry-dashboard/telemetry-dashboard`**: React + Vite dashboard for drivers and fleet admins.
- **`vehicle-simulator`**: Optional Java MQTT simulator publishing telemetry for vehicles `101–110`.

---

## Automatic MySQL Setup (Zero Manual SQL)

No manual `CREATE DATABASE` or SQL imports are required. On startup, the backend automatically:
1. Creates the database (`veyonex_db` by default) via `createDatabaseIfNotExist=true`.
2. Creates/updates all JPA tables via `spring.jpa.hibernate.ddl-auto=update`.
3. Seeds the default `admin` account idempotently (`registrationStatus = APPROVED`).
4. Seeds sample telemetry for vehicles `101–103` when the `telemetry` table is empty (controlled by `SEED_DEMO_DATA=true`).

### Option A: Using an Existing Local MySQL Server
1. Ensure MySQL is running locally (default `localhost:3306`, user `root`, empty password). Copy `.env.example` to `.env` or export environment variables if your credentials differ:
   ```powershell
   $env:DB_HOST="localhost"
   $env:DB_PORT="3306"
   $env:DB_NAME="veyonex_db"
   $env:DB_USERNAME="root"
   $env:DB_PASSWORD="your-mysql-password"
   $env:GEMINI_API_KEY="your-gemini-api-key" # optional
   ```
2. Start the backend:
   ```powershell
   cd telemetry-backend
   mvn spring-boot:run
   ```

### Option B: Without Local MySQL (Docker One-Command Setup)
1. Start MySQL 8.4 with a healthcheck and matching `veyonex_db` database:
   ```powershell
   docker compose up -d
   ```
2. Start the backend (connects to `veyonex_db` automatically with no extra flags; if you set `DB_PASSWORD` in `.env`, pass the same value to the backend):
   ```powershell
   cd telemetry-backend
   mvn spring-boot:run
   ```

*(If you run with a non-empty `DB_PASSWORD` in Docker, note that `mysqladmin ping` inside the container only checks server readiness and does not require the password unless authentication enforces it.)*

---

## Start the Dashboard
```powershell
cd telemetry-dashboard/telemetry-dashboard
npm install
npm run dev
```

Default admin login (seeded automatically on first run if missing; override with `ADMIN_DEFAULT_USERNAME` / `ADMIN_DEFAULT_PASSWORD`):
- Username: `admin`
- Password: `admin123` (change in production)

## Environment Variables
See [.env.example](.env.example) for all supported variables: `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD`, `GEMINI_API_KEY`, `SEED_DEMO_DATA`, `ADMIN_DEFAULT_*`, and optional `HIVEMQ_*` credentials. Never commit real passwords or API keys.

## Useful Notes
- If `GEMINI_API_KEY` is omitted, rate-limited (HTTP 429), or times out, Tier 2 predictive maintenance automatically falls back to `RULE_BASED` checks.
- If `HIVEMQ_BROKER_URL` is omitted, the backend skips connecting to MQTT cleanly while REST APIs, SSE, and demo data continue working.
- Requires **Java 21** (`JAVA_HOME` pointing to JDK 21) and **Maven 3.9+**.
