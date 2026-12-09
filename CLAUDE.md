# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

ISC registration counter: a single-role web app for the counter officer at the Integrated Simulation Centre. Flow:
register a walk-in candidate → group pending candidates into an exam session → email participants and coordinator →
key in results → release (PASS issues a PDF e-certificate; FAIL / ABSENT emails a re-register invite).

- `backend/`: Spring Boot 4.2, Java 25, MySQL 8.4, Liquibase, package `sg.isc.registration`.
- `frontend/`: React 18, Vite, TypeScript, Mantine 7, TanStack Query, react-hook-form + zod.
- `docker-compose.yml`: MySQL (3306, `TZ=Asia/Singapore`) and Mailpit (SMTP 1025, inbox UI http://localhost:8025).

## Commands

Maven is not on PATH in this environment; call it through `MAVEN_HOME`. Run backend commands from `backend/`.

```powershell
docker compose up -d --wait
```

```powershell
& "$([Environment]::GetEnvironmentVariable('MAVEN_HOME','User'))\bin\mvn.cmd" spring-boot:run "-Dspring-boot.run.profiles=local"
```

```powershell
& "$([Environment]::GetEnvironmentVariable('MAVEN_HOME','User'))\bin\mvn.cmd" spotless:apply
```

```powershell
& "$([Environment]::GetEnvironmentVariable('MAVEN_HOME','User'))\bin\mvn.cmd" verify
```

```powershell
& "$([Environment]::GetEnvironmentVariable('MAVEN_HOME','User'))\bin\mvn.cmd" test "-Dtest=SingaporeIdValidatorTest"
```

```powershell
& "$([Environment]::GetEnvironmentVariable('MAVEN_HOME','User'))\bin\mvn.cmd" verify "-Dtest=NONE" "-Dsurefire.failIfNoSpecifiedTests=false" "-Dit.test=ExamSessionControllerIT#testRelease_Twice"
```

- `verify` = Spotless check + unit tests (`*Test`, Surefire) + integration tests (`*IT`, Failsafe). ITs start a
  Testcontainers MySQL, so Docker must be running. Format and run the full suite before pushing.
- The `local` profile reads `backend/src/main/resources/application-local.yml`. It is committed on purpose and holds
  only dev values matching `docker-compose.yml` (login `counter` / `isc12345`). Real secrets (`ISC_DB_*`,
  `ISC_ADMIN_*`) come from the environment; `application.yml` has no defaults for them.
- Reset the database to fresh mock data: stop the backend, `docker compose down -v`, `docker compose up -d --wait`,
  start again. Liquibase context `mock` (the default) loads demo data into an empty database only; ITs use context
  `test` and never see it.

Frontend, from `frontend/` (the dev server on :5173 proxies `/api` to :8080, so the session cookie stays same-origin):

```powershell
npm run dev
```

```powershell
npm run lint; npm run build
```

```powershell
npx prettier --no-semi --single-quote --print-width 120 --write src
```

There is no `.prettierrc`: always pass those Prettier flags, or Prettier reformats everything with its defaults.
`package.json` overrides `rollup` with `@rollup/wasm-node` because Windows Application Control blocks Rollup's native
binary; keep that override.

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
- **Time.** Timestamps are `Instant`, stored as UTC (`hibernate.jdbc.time_zone=UTC`, `connectionTimeZone=UTC`), with
  `@CreatedDate` / `@LastModifiedDate` from Spring Data auditing driven by the `Clock` bean. "Today" and business dates
  use the injected `Clock` (zone `isc.zone`, Asia/Singapore): `LocalDate.now(clock)`, never `LocalDate.now()`.
- **Security.** One role, HTTP-session login (`POST /api/v1/auth/login`), `csrf.spa()` (readable `XSRF-TOKEN` cookie
  echoed as `X-XSRF-TOKEN`), 401 JSON instead of redirects.
- **Liquibase** (`db/changelog/changes/`): changesets are append-only. Never edit an applied one (checksums would break
  existing databases); add a new numbered file and include it in `db.changelog-master.yaml`. 003 (mock data) writes
  `NOW()` in the MySQL server's zone and 004 converts it from +08:00, so mock data assumes MySQL runs in Singapore
  time.

### Frontend

- `src/api/client.ts`: the only `fetch` wrapper. It prefixes `API_BASE` (`/api/v1`), sends the CSRF header on writes,
  and throws `ApiError` carrying `status`, `errorCode` and `fieldErrors` from the problem response. Branch on
  `errorCode`, not on message text. Paginated endpoints return `Page<T>` (`content`, `page`, `size`,
  `totalElements`); use `components/PageControls` for the pager.
- `src/main.tsx`: every successful mutation invalidates all queries, so mutations need no invalidation lists.
- Backend field errors arrive as e.g. `participant.nricValid` (from an `@AssertTrue isNricValid()` rule); forms strip
  the `participant.` prefix and the `Valid` suffix to find the input.
- `src/lib/singaporeId.ts` mirrors the backend NRIC / FIN checksum; keep the two in step.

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
  mock data.
- Race conditions get real concurrent tests (`Concurrently.run`), not mocks.
- Test names are `testMethod_Scenario`. Unit tests (`*Test`) are for pure logic only (`core`). Assertions are AssertJ.
