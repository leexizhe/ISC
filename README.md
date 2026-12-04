# ISC Registration Counter

Web app for the registration counter at the Integrated Simulation Centre (ISC), 500 Dover Road, next to Block T1A of
Singapore Polytechnic. It covers the whole candidate lifecycle:

1. **Register** a walk-in candidate (Local: NRIC + citizenship, or Foreigner: passport, nationality, expiry, optional
   FIN) for a course. Returning candidates are looked up by NRIC or passport number.
2. **Group** pending candidates of one course into an exam session (date, time, simulator/room, coordinator,
   capacity).
3. **Notify**: each candidate gets their exam details, and the exam coordinator gets the roster (HTML table + CSV).
4. **Key in results** (Pass / Fail / Absent plus assessor remarks) and **release** them:
   - Pass: an e-certificate PDF is generated (`ISC-<course>-<year>-<seq>`, valid 2 years for most courses) and emailed.
   - Fail / Absent: an email asks the candidate to come back to the counter and register for the next exam. The
     counter can re-register them with one click (the attempt number increases).

Every email is logged and can be resent from the Email Log or the session page.

## Stack

| Part     | Tech                                                                                       |
|----------|--------------------------------------------------------------------------------------------|
| Backend  | Java 25, Spring Boot 4.2, Spring Data JPA (Hibernate 7), Spring Security, Liquibase, MySQL |
| Mail     | Spring Mail + Thymeleaf templates, OpenPDF for the e-certificate; Mailpit in development    |
| Frontend | React 18, Vite 6, TypeScript, Mantine 7, TanStack Query, react-hook-form + zod              |

## Running locally

Prerequisites: JDK 25, Maven 3.9+, Node 20+, Docker.

```powershell
docker compose up -d
```

```powershell
cd backend; mvn spring-boot:run
```

```powershell
cd frontend; npm install; npm run dev
```

- App: http://localhost:5173 (the Vite dev server proxies `/api` to the backend on :8080)
- Mailpit inbox (all outgoing mail in dev): http://localhost:8025
- Default login: `counter` / `isc12345`. Change it with `ISC_ADMIN_USER` / `ISC_ADMIN_PASSWORD` before the first
  start; the account is created only if it does not exist yet.

If `mvn` is not on your PATH, use `backend\mvnw.cmd` instead.

### Mock data and resetting the database

On an empty database, Liquibase loads demo data (`changes/003-mock-data.yaml` → `mock-data.sql`). It has 16
participants (local and foreign), 5 exam sessions, 21 registrations, 5 e-certs and an email log with one failed email.
The exam dates are relative to the day of the reset:

- two past sessions with results already released;
- one exam today, ready for results entry;
- one notified session next week;
- one planned session that has not been notified yet;
- a pending queue to group.

To wipe everything and start again from the mock data, stop the backend, then recreate the MySQL volume:

```powershell
docker compose down -v
```

```powershell
docker compose up -d --wait
```

Start the backend again; Liquibase rebuilds the schema, courses and mock data. Alternatively, keep the container and
start the backend once with `ISC_DB_RESET=true`, which drops all tables first. Unset it afterwards, or every start
will wipe the data.

The mock data only goes into an empty database, so restarting the backend never duplicates it. To run without it, set
`ISC_LIQUIBASE_CONTEXTS=prod`. Tests never load it.

## Configuration

All settings are in `backend/src/main/resources/application.yml` and can be overridden with environment variables:

| Variable                                                  | Default                                    |
|-----------------------------------------------------------|--------------------------------------------|
| `ISC_DB_URL`, `ISC_DB_USER`, `ISC_DB_PASSWORD`            | `jdbc:mysql://localhost:3306/isc`, `isc`, `isc` |
| `ISC_MAIL_HOST`, `ISC_MAIL_PORT`                          | `localhost`, `1025` (Mailpit)              |
| `ISC_MAIL_USER`, `ISC_MAIL_PASSWORD`, `ISC_MAIL_AUTH`, `ISC_MAIL_STARTTLS` | empty, empty, `false`, `false` |
| `ISC_MAIL_FROM`                                           | `isc-registration@isc.local`               |
| `ISC_COUNTER_PHONE`, `ISC_COUNTER_EMAIL`                  | placeholders shown in email footers        |
| `ISC_LIQUIBASE_CONTEXTS`                                  | `mock` (load demo data into an empty database) |
| `ISC_DB_RESET`                                            | `false` (`true` drops all tables on startup) |

To send real email, point `ISC_MAIL_*` at an SMTP server (for Gmail: `smtp.gmail.com`, port 587, an app password,
`ISC_MAIL_AUTH=true`, `ISC_MAIL_STARTTLS=true`).

## Tests

```powershell
cd backend; mvn test
```

```powershell
cd frontend; npm run lint; npm run build
```

Backend tests run on an in-memory H2 database in MySQL mode with a mocked mail sender. They cover NRIC/FIN checksums,
login, and the full register → group → notify → release → e-cert / re-register flow.

## Notes

- **Course catalogue** is seeded by Liquibase (`backend/src/main/resources/db/changelog/changes/courses.csv`). Fees for
  PLTM (S$610.05), PFSC (S$303.45) and PFSC refresher (S$237.30) come from published ST Engineering calendars; the
  other fees and durations are placeholders. Edit them on the Courses page.
- **NRIC / FIN validation** uses the standard checksum for S, T, F and G prefixes. M-series FINs are only
  format-checked, because their checksum table is not officially published.
- **Personal data**: emails and the e-certificate show masked IDs (e.g. `S****567D`). Full IDs are shown only inside
  the app.
- **Rollup on Windows**: `frontend/package.json` overrides `rollup` with `@rollup/wasm-node` (the official WebAssembly
  build). This machine's Windows Application Control policy blocks Rollup's native `.node` binary, which `vite build`
  would otherwise load.
