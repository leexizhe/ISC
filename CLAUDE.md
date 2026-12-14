# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

ISC registration counter: a single-role web app for the counter officer at the Integrated Simulation Centre. Flow:
register a walk-in candidate → group pending candidates into an exam session → email participants and coordinator →
key in results → release (PASS issues a PDF e-certificate; FAIL / ABSENT emails a re-register invite).

- `backend/`: Spring Boot 4.2, Java 21, MySQL 8.4, Liquibase, package `sg.isc.registration`.
- `frontend/`: React 19, Vite 7, TypeScript 6, Mantine 9, TanStack Query, react-hook-form + Zod 4.
- `docker-compose.yml`: MySQL (host port 6001, `TZ=Asia/Singapore`) and Mailpit (SMTP 6002, inbox UI
  http://localhost:6003).

## Commands

Run backend commands from `backend/` with `mvn` (Maven 3.9+, JDK 21) and frontend commands from `frontend/`. The Vite
dev server (:6004) proxies `/api` to the backend (:6005), so the session cookie stays same-origin.

- `mvn verify` runs the Spotless check, unit tests (`*Test`) and integration tests (`*IT`). The ITs start a
  Testcontainers MySQL, so Docker must be running. Run `mvn spotless:apply` first to fix formatting.
- Start the backend with `mvn spring-boot:run "-Dspring-boot.run.profiles=local"`. `local` reads the committed
  `application-local.yml`, which holds only dev values (login `counter` / `isc12345`); real secrets come from `ISC_*`
  environment variables. Startup creates the schema and courses only, never demo data.
- To reset to fresh demo data: stop the backend, `docker compose down -v`, `docker compose up -d` (not `--wait`, which
  errors when the one-shot `demo-data` container exits), start the backend. The `demo-data` service waits for
  Liquibase to finish, then loads the demo data into a database with no participants. To refresh without recreating
  the volume, run from the repo root:
  `docker compose exec mysql sh -c 'MYSQL_PWD="$MYSQL_PASSWORD" mysql -u"$MYSQL_USER" "$MYSQL_DATABASE" < /demo/demo-data.sql'`.
- `npm run e2e` (from `frontend/`) runs the Playwright tests on their own stack on 5XXX ports (MySQL 5001, Mailpit
  5002 / 5003, frontend 5004, backend 5005). Each run recreates the e2e database empty, and the setup project
  (`e2e/demo-data.setup.ts`) loads the demo data once the backend has created the schema. Docker must be running.
- Windows Application Control blocks native bundler binaries here, so `package.json` overrides `rollup` with
  `@rollup/wasm-node` and Vite stays on 7 (Vite 8 bundles with Rolldown). TypeScript stays on 6 and ESLint on 9 until
  `typescript-eslint` and `eslint-plugin-react-hooks` support the next major versions.

One integration test:

```powershell
mvn verify "-Dtest=NONE" "-Dsurefire.failIfNoSpecifiedTests=false" "-Dit.test=ExamSessionControllerIT#testRelease_Twice"
```

Format frontend code only with these flags. There is no `.prettierrc`, so the defaults would reformat everything:

```powershell
npx prettier --no-semi --single-quote --print-width 120 --write src
```

## Architecture

### Backend packages

One package per domain (`auth`, `course`, `participant`, `registration`, `session`, `certificate`, `mail`,
`dashboard`), plus `common` (errors, paging, `Clock`, properties) and `core` (pure logic with no Spring:
`SingaporeIdValidator`, `CsvFormatter`).

- **No JPA relationships.** Entities store foreign-key ids (`courseId`, `participantId`, `examSessionId`). Responses
  are assembled by batch-loading related rows by id (`RegistrationAssembler`, `ExamSessionService.toResponses`,
  `SessionMailDataLoader`) to avoid N+1 queries.
- **Concurrency.** State changes are conditional `UPDATE ... WHERE <expected state>` repository queries that return the
  row count; 0 rows means a concurrent change or a wrong state, so throw. Every exam-session change first claims the
  session row with a version bump (`ExamSessionRepository.claim` and friends). A lost claim, or a certificate number
  clash, throws `ConcurrentUpdateException`, and the service method is `@Retryable` on exactly that exception with
  backoff and jitter (`@EnableResilientMethods`). `@Retryable` wraps `@Transactional`, so each attempt is a fresh
  transaction. The database also enforces one open (PENDING / SCHEDULED) registration per participant and course with
  a functional unique index (changeset 005).
- **Release flow** (`ExamSessionService.release`): validate roster and results → claim by flipping the session to
  RESULTS_RELEASED → move registrations to `Registration.Result.finalStatus` → `CertificateService.issueAll` (runs
  inside the caller's transaction, `Propagation.MANDATORY`) → publish `MailEvents.ResultsReleased`.
- **Mail.** Services publish `MailEvents`; `MailEventListener` sends after commit (`@TransactionalEventListener
  (AFTER_COMMIT)` + `@Async`), never inside a transaction. `EmailService` logs each email `PENDING`, sends over SMTP,
  then marks `SENT` / `FAILED` with a conditional update; on startup it marks leftover PENDING rows FAILED so they can
  be resent. Each `EmailLog.Type` has an `EmailComposer` bean with the same bean name (`@Component("ECERT")`, ...);
  adding a type means a new enum constant and a new bean, and `EmailService` fails at startup if one is missing.
  Thymeleaf templates in `templates/mail/` receive preformatted strings only (see `MailTemplates`).
- **Photos.** `participant_photo` holds one normalised JPEG per participant (`core.PassportPhoto`: 7:9 ratio check,
  413 × 531 px, metadata stripped); `participant.photo_updated_at` versions the `photoUrl` (`?v=`), so the photo is
  cached for a year. Photo changes lock the participant row first (`findByIdForUpdate`): concurrent upserts of a new
  row otherwise deadlock on MySQL gap locks. The certificate PDF and the e-cert email load the photo when rendering.
- **Time.** Timestamps are `Instant`, stored as UTC (`hibernate.jdbc.time_zone=UTC`, `connectionTimeZone=UTC`), with
  `@CreatedDate` / `@LastModifiedDate` from Spring Data auditing driven by the `Clock` bean. "Today" and business dates
  use the injected `Clock` (zone `isc.zone`, Asia/Singapore): `LocalDate.now(clock)`, never `LocalDate.now()`.
- **Security.** One role, HTTP-session login (`POST /api/v1/auth/login`), `csrf.spa()` (readable `XSRF-TOKEN` cookie
  echoed as `X-XSRF-TOKEN`), 401 JSON instead of redirects.
- **Liquibase** (`db/changelog/changes/`, XML): changesets are append-only. Never edit an applied one (checksums would
  break existing databases); add a new numbered `.xml` file and include it in `db.changelog-master.xml`. The changelog
  was YAML until December 2026; a database created from the YAML files must be recreated (`docker compose down -v`),
  as Liquibase identifies a changeset by id, author and file path. `main` holds the schema and the course catalogue
  only. The demo data is test data and not a changeset: a plain SQL script, `src/test/resources/db/demo/demo-data.sql`,
  mounted at `/demo` and loaded by the `demo-data` compose service (dev) or `e2e/demo-data.setup.ts` (e2e), never by
  Liquibase. It starts by truncating every data table (not `course` or `app_user`), so it stays re-runnable; a new data
  table must be added to that list. It replaced main's old `003-mock-data`; 004 stays because it is applied. Demo
  timestamps use `UTC_TIMESTAMP()`, dates `CURDATE()`. The e2e specs depend on specific demo rows and ids
  (`frontend/e2e/demo-data.ts`): keep the two in step.

### Frontend

- `src/api/client.ts`: the only `fetch` wrapper. It prefixes `API_BASE` (`/api/v1`), sends the CSRF header on writes,
  and throws `ApiError` carrying `status`, `errorCode` and `fieldErrors` from the problem response. Branch on
  `errorCode`, not on message text. Paginated endpoints return `Page<T>` (`content`, `page`, `size`,
  `totalElements`); use `components/PageControls` for the pager.
- `src/main.tsx`: every successful mutation invalidates all queries, so mutations need no invalidation lists.
- Backend field errors arrive as e.g. `participant.nricValid` (from an `@AssertTrue isNricValid()` rule); forms strip
  the `participant.` prefix and the `Valid` suffix to find the input.
- `src/lib/singaporeId.ts` mirrors the backend NRIC / FIN checksum; keep the two in step.
- Dates stay `'YYYY-MM-DD'` strings end to end: Mantine date inputs emit them, form schemas check them with
  `z.iso.date()`, and the API takes and returns them. Don't convert to `Date` in form state.
- React Hooks lint (v7, React Compiler rules) rejects `setState` inside `useEffect`. To reset state when data changes,
  compare against the previous value during render (see `SessionDetailPage`), and read form fields with `useWatch`.
  Create and revoke object URLs in event handlers, not in effects: StrictMode runs effect cleanups an extra time.
- **E2E** (`e2e/`, Playwright): specs in `e2e/specs/`, thin page objects in `e2e/pages/`, fixtures in
  `e2e/fixtures.ts`. Tests share the demo data and run one at a time with no retries; each spec uses only its own demo
  rows (`e2e/demo-data.ts`), and anything new gets a unique NRIC and an `@isc.test` email (`e2e/support/testData.ts`).
  Locate by role, label and text; give icon-only buttons an `aria-label`. Emails are checked through the e2e Mailpit
  API (`e2e/support/mailpit.ts`). Tests drive the installed Edge (`PW_CHANNEL`), because Application Control blocks
  Playwright's downloaded browsers.

## Backend conventions

Formatting is `palantir-java-format` (4-space indent, 120 columns) via Spotless. It does not wrap comments: wrap
comments and Javadoc to 120 columns by hand.

### Class shape

- Beans are `@Slf4j @Service @RequiredArgsConstructor` (or `@Component`), with every dependency `private final`.
  Constants (`private static final`) go at the top; no magic numbers or strings in method bodies.
- Helper naming: `validateX` throws (and logs `log.warn` first), `isX` / `hasX` return a boolean, `buildX` / `createX`
  construct objects, `getX` loads or throws a not-found exception.
- Lombok: `@Getter @Setter` on entities, `@Getter` on enums and exceptions that carry data. No `@Data`, `@Value`,
  `@SneakyThrows`, `@Builder` on entities.
- Controllers are pass-through: one service call per endpoint, no branching, no try/catch, no repositories.

### API and errors

- Every path starts with `ApiPaths.API_V1` (`/api/v1`).
- Request and response DTOs are records. Responses have a static `from(...)`. Requests validate with Bean Validation;
  cross-field rules are `@AssertTrue boolean isXxxValid()` methods, reported on the field `xxxValid`.
- Paginated reads take `@Valid @ModelAttribute PageQuery` and return `PageResponse<T>`. The service fixes the sort
  order.
- Errors are RFC 9457 `ProblemDetail` with an `errorCode` property, built only by `GlobalExceptionHandler`. Status
  mapping: 400 validation / malformed, 401 credentials, 404 not found, 409 conflict / concurrent change, 422 business
  rule, 500 anything else (generic message, stack trace logged).
- Each service throws its own domain exception (`CourseException`, `ExamSessionException`, ...) extending
  `IscException` with an `ErrorCode`. The `ErrorCode` enum owns the HTTP status; add a constant rather than reusing a
  vague one.
- Enums are stored by name (`EnumType.STRING`). Associated data is a final field set by the constructor (e.g.
  `Registration.Result.finalStatus`), not a switch elsewhere. Switches over enums are exhaustive arrow switches with no
  `default`, so a new constant fails compilation.

### Persistence

- JPQL is a text block with `@Param`. Optional filters use the null-guard idiom `(:x IS NULL OR e.x = :x)`.
- New rows that use a `version` column set it to 0 explicitly.

### Configuration and observability

- Settings bind to validated `@ConfigurationProperties` records (`IscProperties`).
- Actuator exposes only `health`, `info`, `metrics` and `prometheus` (the last is reachable without a login; restrict
  it by network in production). Trace ids (Micrometer Tracing with the Brave bridge, W3C) appear on every log line.
  Virtual threads are on.
- Log with parameters in `key={}` form: `log.info("Registration created registrationId={} courseId={}", ...)`. Domain
  metrics are Micrometer counters and timers named `isc.*`.

### Tests

- Integration tests extend `testutil.BaseControllerIT`: real HTTP against a random port, session cookie and CSRF
  header handled by `ApiClient`, logged in before each test. Only the network boundary (`JavaMailSender`) is a
  `@MockitoBean`, stubbed in named helpers (`stubMailSender`, `verifyMailsSent`).
- Request bodies are JSON text blocks with `.formatted(...)`, sent through typed per-endpoint wrappers in the base
  class (`register`, `createSession`, `release`, ...). Assert with `assertSuccess(response)` or
  `assertProblem(response, status, errorCode)`.
- Every test creates its own data with unique ids (`TestIds.randomNric()`); never depend on another test's rows or on
  demo data (ITs never load it).
- Race conditions get real concurrent tests (`Concurrently.run`), not mocks.
- Test names are `testMethod_Scenario`. Unit tests (`*Test`) are for pure logic only (`core`). Assertions are AssertJ.
