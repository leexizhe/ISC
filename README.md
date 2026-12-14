# ISC Registration Counter

A web app for the registration counter at the Integrated Simulation Centre (ISC). The counter officer:

1. **Registers** a walk-in candidate for a course (with an optional passport photo).
2. **Groups** pending candidates of one course into an exam session.
3. **Notifies** the candidates and the exam coordinator by email.
4. **Keys in results** (Pass / Fail / Absent) and **releases** them. Pass gets an e-certificate PDF by email. Fail and
   Absent get an email asking them to register again.

Every email is logged and can be resent.

Built with Java 21 + Spring Boot 4 + MySQL (backend) and React 19 + Vite + Mantine (frontend).

## Start the app

You need JDK 21, Maven 3.9+, Node 20+ and Docker. Run each command from the project folder.

1. Start MySQL and Mailpit (the fake mail inbox):

   ```powershell
   docker compose up -d
   ```

2. Start the backend:

   ```powershell
   cd backend; mvn spring-boot:run "-Dspring-boot.run.profiles=local"
   ```

3. Start the frontend:

   ```powershell
   cd frontend; npm install; npm run dev
   ```

4. Open http://localhost:6004 and log in with `counter` / `isc12345`.

Sent emails go to Mailpit, not to real people: http://localhost:6003.

On a new database, the demo data loads by itself a few seconds after the backend starts.

## Reset the demo data

Stop the backend, run this, then start the backend again:

```powershell
docker compose down -v; docker compose up -d
```

## Try it by hand: test participants

Seven demo participants are named after what to try with them. They are the same ones the automated tests use, so
anything a test does, you can do by hand right after a reset.

| Participant | ID number | What to try |
|---|---|---|
| LOOKUP TEST - RETURNING PARTICIPANT | S7834521G | New Registration → type the NRIC → **Look up**. The form fills in. |
| DUPLICATE TEST - ALREADY PENDING FOR BSC | T0156789B | Look up, choose course **BSC**, **Register**. It is refused: already pending. |
| REREGISTER TEST - ABSENT FOR PLTM | passport Z4567890 | Open the participant. On the Absent PLTM row, click **Re-register**. Attempt 2 is now pending. |
| PHOTO TEST - NO PHOTO YET | S8123456F | Open the participant. **Add photo**, then **Replace**, then **Remove**. |
| SESSION TEST - WILL PASS PFSC | passport X1234567 | Pending List → tick both SESSION TEST people → **Group into exam session** → **Send notifications** → mark this one **Pass** → **Release results**. An e-cert email arrives in Mailpit. |
| SESSION TEST - WILL FAIL PFSC | passport C1234567 | Same session: mark **Fail**. After release, a "register for the next exam" email arrives; **Re-register** makes attempt 3. |
| EMAIL TEST - BOUNCED NOTICE | passport MA123456 | Email Log → filter **Failed** → **Resend**. The email arrives in Mailpit. |

The other 9 participants have realistic names, for demos. The demo data also has past sessions with released results,
an exam today, upcoming sessions and a pending queue (dates move with the day you reset).

## Run the tests

| What | Command | Needs |
|---|---|---|
| Backend: formatting, unit and integration tests | `cd backend; mvn verify` | Docker |
| Frontend: lint and type check | `cd frontend; npm run lint; npm run build` | |
| End-to-end: the app in a real browser | `cd frontend; npm run e2e` | Docker |

- Formatting error in `mvn verify`? Run `cd backend; mvn spotless:apply`.
- `npm run e2e` uses its own copy of everything on 5XXX ports, so your app on 6XXX can keep running. Each run starts
  from fresh demo data.
- After a failed e2e run, `npm run e2e:report` shows what happened, with screenshots.
- The e2e tests use the installed Microsoft Edge, because this PC blocks the browsers Playwright downloads. On another
  PC: `npx playwright install chromium`, then set `PW_CHANNEL=chromium`.

### Watch the e2e tests live

Run these from `frontend/`. Each one starts the e2e stack and loads fresh demo data first, like `npm run e2e`.

| To | Command |
|---|---|
| Pick tests and watch them step by step (best place to start) | `npm run e2e:ui` |
| Watch every test run in real Edge windows | `npm run e2e -- --headed` |
| Watch one spec file, e.g. the photo tests | `npm run e2e -- --headed photo` |
| Pause on every step and click through it yourself | `npm run e2e -- --debug photo` |

- **`e2e:ui`** opens the Playwright window. Click ▶ next to a test (or at the top for all of them). The middle pane
  shows the page; click any step on the left to see the page as it was at that moment. The eye icon next to a file
  re-runs its tests whenever you save it.
- **`--headed`** runs at full speed, so it is quick to watch. Add `--project=desktop` or `--project=mobile` to run one
  layout only.
- **`--debug`** opens Edge with the Playwright Inspector: press ▶ (Resume) to run, or Step over to go one action at a
  time.
- The word after the flags (`photo` above) picks spec files whose name contains it, from `e2e/specs/`.

## Ports

| Service | App (dev) | E2E tests |
|---|---|---|
| MySQL | 6001 | 5001 |
| Mailpit (SMTP / inbox) | 6002 / http://localhost:6003 | 5002 / http://localhost:5003 |
| Frontend | http://localhost:6004 | 5004 |
| Backend | 6005 | 5005 |

## Settings

Settings live in `backend/src/main/resources/application.yml`. The `local` profile fills in dev-only values from
`application-local.yml` (never put a real password there). Anywhere else, set these environment variables:

| Variable | What |
|---|---|
| `ISC_DB_USER`, `ISC_DB_PASSWORD` | MySQL account (required) |
| `ISC_ADMIN_USER`, `ISC_ADMIN_PASSWORD` | Counter login, created on first start (required) |
| `ISC_DB_URL` | Default `jdbc:mysql://localhost:6001/isc?connectionTimeZone=UTC` |
| `ISC_MAIL_HOST`, `ISC_MAIL_PORT` | Default `localhost`, `6002` (Mailpit) |
| `ISC_MAIL_USER`, `ISC_MAIL_PASSWORD`, `ISC_MAIL_AUTH`, `ISC_MAIL_STARTTLS` | For a real SMTP server. Gmail: `smtp.gmail.com`, port 587, an app password, both flags `true` |
| `ISC_MAIL_FROM` | Default `isc-registration@isc.local` |
| `ISC_COUNTER_PHONE`, `ISC_COUNTER_EMAIL` | Shown in email footers |
| `ISC_DB_RESET` | `true` drops all tables on startup (default `false`) |

**Azure Database for MySQL:** set `ISC_DB_URL` to
`jdbc:mysql://<server>.mysql.database.azure.com:3306/isc?sslMode=REQUIRED&connectionTimeZone=UTC` plus the user and
password, and run the packaged jar. The jar never contains demo data.

## Good to know

- **Where things live:** the database structure and course list are created by Liquibase when the backend starts
  (`backend/src/main/resources/db/changelog/`). The demo data is a separate script,
  `backend/src/test/resources/db/demo/demo-data.sql`, loaded by the `demo-data` container in `docker-compose.yml`.
- **Courses:** fees for PLTM, PFSC and PFSC refresher come from published ST Engineering calendars; the rest are
  placeholders. Edit them on the Courses page.
- **NRIC / FIN** checksums are checked for S, T, F and G. M-series FINs are only format-checked.
- **Photos** are stored in MySQL, cropped to passport size (35 × 45 mm, 413 × 531 px) with location data removed, and
  printed on the e-certificate. Upload limit 5 MB.
- **Personal data:** emails and certificates show masked IDs (e.g. `S****567D`).
- **Times** are stored in UTC; MySQL runs in Singapore time so "today" is right.
- **Windows:** this PC blocks some native build tools, so the frontend stays on Vite 7 with the WebAssembly Rollup.
- Code conventions for contributors are in `CLAUDE.md`.
