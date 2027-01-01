# PatikaCV — Online CV Application

A Spring Boot online CV project built for the Patika Java course requirements: role-based access
(ADMIN → human resources, USER → CV owner), layered architecture, Spring Data JPA with
`@OneToMany` / `@ManyToOne`, Spring Security with BCrypt, 3-attempt login lock, a full CV profile
screen, HR candidate pool with database filtering, KVKK retention periods, CV scoring, downloadable
CV text, audit logging, database + CSV file persistence, paging, Swagger UI, UML/EER diagrams, and a
custom Thymeleaf + Bootstrap 5 + jQuery front end.

The UI is in Turkish; all code, comments, documentation, and commit messages are in English.

![HR dashboard](docs/screenshots/06-admin-dashboard.png)

---

## 1. Quick start

### Requirements

- JDK 17 or newer (developed and tested with JDK 21)
- Maven 3.9+ (or run from IntelliJ IDEA)

### Run with H2 (default, file database)

```bash
cd online-cv-app
mvn spring-boot:run
```

Or build the jar once and run it:

```bash
mvn clean package
java -jar target/online-cv-app-1.0.0.jar
```

Open <http://localhost:8080>. The other three projects in this repository also use port 8080; to run
them at the same time start this one with `--server.port=8083` or
`mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=8083`.

| Account | Username | Password | Role |
|---|---|---|---|
| HR administrator | `admin` | `Admin123!` | ADMIN |
| User (Ayşe) | `ayse` | `User123!` | USER |
| User (Mehmet) | `mehmet` | `User123!` | USER |
| User (Zeynep) | `zeynep` | `User123!` | USER |
| User (Can) | `can` | `User123!` | USER |
| User (Deniz) | `deniz` | `User123!` | USER |

The database starts with demo data on an empty database: 1 HR admin, 5 CV users with complete CVs,
and 3 KVKK retention examples — 3 valid, 1 expiring within 30 days (Mehmet), 1 expired (Can) — plus
login history and audit rows. Delete `data/cvdb.mv.db` (and `logs/`) to reset the demo.

### Run with PostgreSQL (optional profile)

```bash
docker compose up -d
mvn spring-boot:run -Dspring-boot.run.profiles=postgres
# or: java -jar target/online-cv-app-1.0.0.jar --spring.profiles.active=postgres
```

Defaults: `jdbc:postgresql://localhost:5432/cvdb`, user `cv`, password `cv` (override with
`DB_URL`, `DB_USERNAME`, `DB_PASSWORD` environment variables). Schema is created by Hibernate
(`ddl-auto=update`).

### H2 console (development only)

<http://localhost:8080/h2-console> — JDBC URL `jdbc:h2:file:./data/cvdb`, user `sa`, empty password.
It is enabled only in the default profile and should be disabled in production
(`spring.h2.console.enabled=false`).

### Tests

```bash
mvn test
```

22 integration tests cover registration + mandatory KVKK consent, BCrypt, CSV persistence,
3-attempt lock/unlock, profile updates and retention recalculation, retention renewal, candidate
filters (including "military DONE + 5 years experience" and KVKK status), paging, CV score
strategies, retention status boundaries, text CV generation, dashboard aggregations, audit trail,
CSV exports and MockMvc security flows.

---

## 2. Screens in 5 minutes

1. **Login** as `ayse` (click the demo credential box to fill the form).
2. **Kullanıcı Paneli**: CV score, KVKK retention strip, CV summary, missing items and recent
   activity. Try changing the retention period with **Süreyi Yenile**.
3. Open **CV Önizleme**: document-style CV, score panel, KVKK status; use **CV'yi İndir** for a
   plain-text `.txt` CV or **Yazdır** for the print view.
4. Open **CV Bilgilerim**: edit all CV fields, including retention period; password is shown masked.
5. Log out, log in as `admin`: **İK Paneli** shows user count, valid/expiring/expired CV counts,
   average experience, field distribution, new users and today's logins.
6. **CV Havuzu**: filter by search text, field, city, education, military status, minimum
   experience, KVKK retention status and account status. Example: `Askerlik: Yapıldı` +
   `Min. deneyim: 5` returns Ayşe; `KVKK durumu: Süresi doldu` returns Can; `30 gün içinde dolacak`
   returns Mehmet.
7. Open a CV detail: full CV content, CV strength/completeness scores, KVKK consent and retention
   dates, masked password, login history. Blocked accounts can be unlocked here.
8. **Denetim Kayıtları**: filter audit events; **CSV İndir** buttons export current database state.
9. **Lock test**: log out and try a user account with a wrong password 3 times → account is blocked;
   as admin unlock it from the CV detail page.
10. Open **API Dokümantasyonu** in the admin sidebar (Swagger UI) while logged in as admin.

Screenshots of every screen are in [`docs/screenshots/`](docs/screenshots/).

---

## 3. Course requirements → implementation

| Requirement | Where it is implemented |
|---|---|
| Front end with Thymeleaf / React / Angular | Thymeleaf 3 + custom HTML5/CSS3, Bootstrap 5.3, jQuery 3.7 (all assets vendored for offline use) |
| At least 2 roles | `Role` enum: `ADMIN` (İnsan Kaynakları), `USER` (Kullanıcı); `/admin/**` vs `/user/**` in `SecurityConfig` |
| Data saved to database (H2/PostgreSQL/MySQL) | H2 file database by default (`./data/cvdb`), PostgreSQL profile + `docker-compose.yml` |
| Services layer | `AuthService`, `CvUserService`, `CvScoreService`, `CvDocumentService`, `DashboardService`, `AuditService` |
| Layered architecture (Spring Boot) | `web` → `security` → `service` → `repository` → `domain`, DTO/ViewMapper between web and entities |
| Lombok, Swagger UI and other libraries | Lombok (`@Getter`, `@SuperBuilder`, …), springdoc-openapi 2.8.17 (Swagger UI), Spring Security, Validation, Spring Data JPA |
| Custom front-end design | `static/css/app.css` design system (plum/rose-gold palette, custom auth pages, CV paper preview, score bars, responsive sidebar) |
| OOP: interface, abstract, inheritance | `CvScoreStrategy` interface → 2 strategies; `AbstractCsvExporter<T>` → `CvUserCsvExporter`; `BaseEntity` → entities; `FileStorageService` → `CsvFileStorageService` |
| Stream API | `DashboardService` (field distribution, average experience), `CvUserSpecifications`, `CvScoreService`, `PagingUtils`, `PageLinks`, `CsvFileStorageService` |
| Optional | Repository return types, `AccountUserDetailsService.loadUserByUsername(...).or(...)`, `findByUsernameIgnoreCase(...)` |
| enum | `Role`, `AccountStatus`, `JobField`, `City`, `EducationLevel`, `MilitaryStatus`, `CvRetentionPeriod`, `RetentionStatus`, `CvScoreType`, `AuditEventType`, `ErrorCode` |
| Design patterns | Strategy (CV scoring), Builder (text CV), Template Method (CSV export), Specification, Facade, Adapter, Observer, Repository, DTO/Mapper, Singleton — see §5 |
| Clean code / SOLID | Small cohesive services, constructor injection, validation before mutation, exception hierarchy, state rules on enums — see §6 |
| UML diagram | [`docs/uml-class-diagram.png`](docs/uml-class-diagram.png), [`docs/uml-service-diagram.png`](docs/uml-service-diagram.png), [`docs/uml-patterns-diagram.png`](docs/uml-patterns-diagram.png), [`docs/uml-layer-architecture.png`](docs/uml-layer-architecture.png), [`docs/uml-sequence-register.png`](docs/uml-sequence-register.png) + `.puml` sources |
| Database EER diagram | [`docs/eer-diagram.png`](docs/eer-diagram.png) + [`docs/eer-diagram.puml`](docs/eer-diagram.puml) |
| Logging | Logback rolling files `logs/onlinecv.log` + dedicated `logs/audit.log`; every event also persisted to `audit_events` |
| Passwords masked | BCrypt hashing (`PasswordConfig`), never stored/logged in clear text; UI/API return `••••••••`; CSV contains no password material |
| Users saved to database **and** I/O file | Registration + seed append to `data/cv-users.csv`; admin CSV export; CSV exporter streams current DB state |
| Paging | HR CV pool and HR audit trail; sizes 5/10/20/50 |
| Admin (1) – User (N) relation | `Admin @OneToMany users`, `CvUser @ManyToOne admin` (`admin_id` FK); HR queries use explicit `INNER JOIN` in JPQL and Specification joins |
| Register / Login with Spring Security | `/register` creates a CV user with BCrypt password; `/login` form login + custom success/failure handlers |
| 3 login attempts then block | `AuthService.recordFailedLogin` + `LoginFailureHandler`; status `BLOCKED` → `isAccountNonLocked() == false`; HR can unlock |
| User info screen | `/user/profile` (and registration form): first/last name, phone, city, field, career headline, experience years, education, school, department, graduation year, military status, skills, languages, certificates, work experience, summary |
| HR accesses registered people and filters in DB | `/admin/candidates` with `Specification` filters: text, field, city, education, military status, minimum experience, KVKK retention status, account status + paging; e.g. `military=DONE&minExperience=5` |
| User provides username, surname, experience and CV retention date (KVKK) | Registration/profile fields + `CvRetentionPeriod` (6/12/24/36 months) + computed `cvRetentionUntil` + mandatory `kvkkConsent` and `consentAt` |
| Every operation logged | `AuditService` DB rows + `AUDIT` logger file: registration, login success/failure/block, admin login, CV update, KVKK renewal, CV download, unlock, export |

---

## 4. Architecture

```
web (Thymeleaf controllers + REST API + DTOs + error handlers)
  │
security (Spring Security filter chain, UserDetails adapter, success/failure handlers)
  │
service (AuthService, CvUserService, CvScoreService + scoring strategies,
         CvDocumentService + text Builder, DashboardService, AuditService, ViewMapper,
         CSV exporter, file storage)
  │
repository (Spring Data JPA repositories + JPQL queries + Specifications, paging, locks)
  │
domain (JPA entities, enums, BaseEntity)
```

Supporting infrastructure:

- `config/` — `SecurityConfig`, `PasswordConfig`, `OpenApiConfig`, `TimeZoneConfig`, `DataInitializer`
- `service/score/` — `CvScoreStrategy`, `StandardCvScoreStrategy`, `CompletenessCvScoreStrategy`
- `service/document/` — `CvTextDocumentBuilder`, `CvDocumentService`
- `service/export/` — `AbstractCsvExporter`, `CvUserCsvExporter`
- `service/event/` — `CvUserRegisteredEvent`, `FilePersistenceListener` (Observer)
- `util/` — `MaskingUtils`, `PagingUtils`, `PageLinks`
- `src/main/resources/templates/` — Thymeleaf views (`auth`, `user`, `admin`, fragments, error pages)
- `src/main/resources/static/` — custom CSS, jQuery helpers, vendored Bootstrap 5.3.8 / Bootstrap Icons 1.13.1 / jQuery 3.7.1 / Inter font

### Package structure

```
com.patika.onlinecv
├── OnlineCvApplication.java
├── config/            SecurityConfig, PasswordConfig, OpenApiConfig, TimeZoneConfig, DataInitializer
├── domain/            BaseEntity, Admin, CvUser, AuditEvent
│   └── enums/         Role, AccountStatus, JobField, City, EducationLevel, MilitaryStatus,
│                      CvRetentionPeriod, RetentionStatus, CvScoreType, AuditEventType
├── dto/               form requests + read models (CvUserSummary, CvUserDetail, CvDashboard, AdminDashboard, ...)
├── exception/         BusinessException hierarchy + ErrorCode
├── repository/        AdminRepository, CvUserRepository, AuditEventRepository, CvUserSpecifications
├── security/          AccountUserDetails, AccountUserDetailsService, success/failure handlers
├── service/           AuthService, CvUserService, CvScoreService, DashboardService, AuditService,
│                      ViewMapper, FileStorageService, CsvFileStorageService
│   ├── command/       RegisterCommand, ProfileUpdateCommand, RetentionRenewCommand
│   ├── document/      CvTextDocumentBuilder, CvDocumentService
│   ├── event/         CvUserRegisteredEvent, FilePersistenceListener
│   ├── export/        AbstractCsvExporter, CvUserCsvExporter
│   ├── result/        LoginOutcome
│   └── score/         CvScoreStrategy, StandardCvScoreStrategy, CompletenessCvScoreStrategy,
│                      CvScoreResult, CvScoreSummary
├── util/              MaskingUtils, PagingUtils, PageLinks
└── web/               AuthController, HomeController, UserController, AdminController, GlobalModelAttributes
    ├── api/           AdminApiController, ApiError
    └── exception/     GlobalExceptionHandler (MVC pages), ApiExceptionHandler (REST)
```

---

## 5. Design patterns

| Pattern | Implementation | Why |
|---|---|---|
| **Strategy** | `CvScoreStrategy` + `StandardCvScoreStrategy` (weighted content quality) + `CompletenessCvScoreStrategy` (8 filled sections) | Two independent scoring perspectives without touching the dashboard/detail code |
| **Registry / Factory** | Spring injects both strategies into `CvScoreService`; constructor builds an `EnumMap` and validates every `CvScoreType` has a strategy | Adding a new score is a new bean |
| **Builder** | `CvTextDocumentBuilder` offers fluent `heading`, `subheading`, `line`, `section`, `paragraph`, `build`; `CvDocumentService` composes the downloadable CV | Readable CV document assembly with consistent spacing |
| **Template Method** | `AbstractCsvExporter<T>.export()` writes header and rows; `CvUserCsvExporter` provides columns | CSV format logic shared and reusable |
| **Specification** | `CvUserSpecifications` with `JpaSpecificationExecutor` | Composable filters: text, field, city, education, military, minimum experience, retention state, account status |
| **Facade** | `CvUserService` hides email uniqueness, field updates, retention recalculation, persistence and audit | Controllers call one method per use case |
| **Adapter** | `AccountUserDetails.fromAdmin/fromUser` adapts entities to Spring Security `UserDetails` | Domain stays independent of the security framework |
| **Observer** | Spring `ApplicationEventPublisher` → `FilePersistenceListener` (`@TransactionalEventListener(AFTER_COMMIT)`) | CSV I/O runs only after the DB transaction commits |
| **Repository** | Spring Data JPA repositories | Persistence abstraction, derived queries + JPQL + paging |
| **DTO / Mapper** | `ViewMapper` converts entities to read models | No entity leaks to views/API; masked password field |
| **Singleton** | All `@Service`/`@Component` beans are singleton-scoped by Spring | Stateless services |

Other design choices: pessimistic row locks (`PESSIMISTIC_WRITE`) on user and login rows;
`@Version` optimistic lock on `CvUser`; unique constraints on username/email; state rules in
`RetentionStatus.from(...)` and `CvRetentionPeriod.calculateUntil(...)`.

---

## 6. OOP, SOLID and clean code notes

- **Encapsulation**: entities expose behaviour (`CvUser.getFullName()`, `isBlocked()`), enums carry
  rules (`CvRetentionPeriod.calculateUntil`, `RetentionStatus.from`, `MilitaryStatus.satisfiesRequirement`).
- **Single responsibility**: `AuthService` (registration/login rules), `CvUserService` (profile,
  KVKK renewal, HR CV pool), `CvScoreService` (scoring), `CvDocumentService` (text CV),
  `DashboardService` (dashboard read models), `AuditService` (audit persistence + log).
- **Open/closed**: new score strategy = new `CvScoreStrategy` bean; new export format = new
  `AbstractCsvExporter` subclass; callers stay untouched.
- **Liskov**: both score strategies share `CvScoreResult evaluate(CvUser)`; all exporters share
  `export(Writer, List<T>)`.
- **Interface segregation**: `CvScoreStrategy` only exposes `type()` and `evaluate()`; `FileStorageService`
  only file operations.
- **Dependency inversion**: controllers depend on services, services on repository interfaces;
  constructor injection everywhere; no field injection, no static service locators.
- **Optional** is used instead of `null` checks for lookups (`AccountUserDetailsService`, repositories).
- **Stream API** is used for field distribution, average experience, score strategy map, filters,
  date/percentage computations and CSV generation.
- **Enums** are persisted as strings (`@Enumerated(EnumType.STRING)`) and used as map keys/filters;
  `RetentionStatus` is derived (not stored) so it can never go stale.
- **Error handling**: `BusinessException` → `DuplicateResourceException`, `ResourceNotFoundException`;
  MVC controllers show Turkish flash messages or re-render the form with an error; REST advice returns
  JSON errors; MVC advice renders `error/403`, `error/404`, `error/500`.
- **Validation**: Jakarta Validation on DTOs (`@NotBlank`, `@Email`, `@Pattern`, `@AssertTrue` for
  KVKK consent, `@Min`/`@Max`) plus service-level guards (duplicate email, graduation year,
  experience range, missing retention period).
- **Clean code**: small methods with intent-revealing names, no duplicated business rules, constants
  for limits (`AuthService.MAX_LOGIN_ATTEMPTS`, `EXPIRING_DAYS`), Turkish UI messages centralized.

---

## 7. Database and EER

![EER diagram](docs/eer-diagram.png)

- `admins` 1 — N `cv_users` via `cv_users.admin_id` (`Admin.users` `@OneToMany`, `CvUser.admin`
  `@ManyToOne`, lazy fetch, non-null FK).
- `cv_users` 0..1 — N `audit_events` via nullable `cv_user_id` (HR events have no user).
- Unique constraints: `admins.username`, `admins.email`, `cv_users.username`, `cv_users.email`.
- Indexes: `cv_users(admin_id)`, `cv_users(username)`, `cv_users(field)`, `cv_users(city)`,
  `cv_users(cv_retention_until)`, `audit_events(type, created_at)`, `audit_events(cv_user_id)`.
- Seed data (only when the database is empty) creates the demo accounts, 5 CV users, audit rows and
  login history, and writes the same user rows to `data/cv-users.csv`.

### KVKK retention model

- Registration requires an explicit `kvkkConsent` checkbox (`@AssertTrue` + service guard); the
  consent timestamp is stored in `consent_at`.
- The user selects `CvRetentionPeriod`: 6 months, 1 year, 2 years or 3 years. The service computes
  `cvRetentionUntil = today + months` and stores it on the user.
- `RetentionStatus` is derived on read:
  - **ACTIVE**: more than 30 days remaining (`until > today + 30`),
  - **EXPIRING_SOON**: 0–30 days remaining (`today ≤ until ≤ today + 30`),
  - **EXPIRED**: `until < today`.
- The user can renew/change the period from the dashboard (`POST /user/retention`) or by editing the
  profile when the period changes; both recompute the end date from today and write an audit event.
- HR sees the retention date and status in the CV pool/detail and can filter by
  `ACTIVE`, `EXPIRING_SOON` or `EXPIRED`. Expired CVs are **not deleted automatically**; they are
  flagged and the user can renew them — no destructive background job is used.
- This is a course-level KVKK-aware design, not legal advice; a production deployment should add
  data-deletion/anonymisation workflows and legal review.

---

## 8. Security

- **Spring Security 6** form login on `/login`, logout on `POST /logout`, CSRF enabled for all
  forms, session fixation protection, `JSESSIONID` invalidation on logout.
- **BCrypt** password hashing (`PasswordConfig`); password hashes are never returned by DTOs or
  written to CSV/logs. Profile screens show `••••••••` and explain that the password is
  BCrypt-hashed.
- **Roles**: `/user/**` requires `ROLE_USER`; `/admin/**` and `/api/**` require `ROLE_ADMIN`;
  other pages require authentication. Login page, register page, static assets, Swagger UI and H2
  console are public (H2 console is development-only).
- **3-attempt rule**: wrong password → `LoginFailureHandler` calls `AuthService.recordFailedLogin`;
  counter and `accountStatus` are updated atomically; the third failure sets `BLOCKED`; subsequent
  logins show the blocked message. `AccountUserDetails.isAccountNonLocked()` enforces the block at
  authentication time. HR can unlock from the CV detail page (audited as `USER_UNLOCKED`). Admin
  accounts are not locked by this user rule.
- **API security**: unauthenticated `/api/**` returns `401`; non-admin returns `403`.
  Swagger UI is public for documentation, but `Try it out` calls require an authenticated admin
  session in the same browser.
- **Headers**: `X-Frame-Options: SAMEORIGIN` for the H2 console, CSRF ignored only for
  `/h2-console/**`.

---

## 9. Logging, audit and file I/O

- `logs/onlinecv.log` — application log, rolling by day/size (Logback, `logback-spring.xml`).
- `logs/audit.log` — dedicated `AUDIT` logger: one structured line per business event with type,
  actor, user id, IP, message.
- `audit_events` table — the same events persisted for the HR UI:
  `REGISTER`, `LOGIN_SUCCESS`, `LOGIN_FAILED`, `LOGIN_BLOCKED`, `ADMIN_LOGIN`, `CV_UPDATED`,
  `RETENTION_RENEWED`, `CV_DOWNLOADED`, `USER_UNLOCKED`, `EXPORT`.
- **Sensitive data masking**: emails in audit messages are masked (`a***@domain`), phone numbers are
  masked (`***2233`), passwords are never logged, IPs are stored for login/audit traceability.
- **CSV files** (UTF-8):
  - `data/cv-users.csv` — appended on registration and seed; fields:
    `created_at,id,username,first_name,last_name,email,phone,city,field,headline,experience_years,education_level,school_name,military_status,retention_period,cv_retention_until,kvkk_consent,status`
    — no password column.
  - HR export endpoint streams the **current database state** with a UTF-8 BOM for Excel:
    `GET /admin/export/candidates.csv` (audited as `EXPORT`).
  - `FileStorageService.readCvUserRecords()` provides the file input side and is covered by tests.
  - Seed data is also written to the CSV file, so the I/O file is populated on first run.
- **CV text download**: `GET /user/cv/download` returns `cv-{username}.txt` built by
  `CvDocumentService` (UTF-8 with BOM) and is audited as `CV_DOWNLOADED`.
- File writes are best-effort after commit: an I/O error is logged and never rolls back a CV
  transaction.

---

## 10. Paging

| Page | Endpoint | Notes |
|---|---|---|
| HR CV pool | `GET /admin/candidates` | text, field, city, education, military, min experience, KVKK status, account status; sizes 5/10/20/50 |
| HR audit trail | `GET /admin/audits` | event type filter; sizes 5/10/20/50 |

`PagingUtils` clamps page/size to safe values and builds encoded filter query strings; `PageLinks`
builds links and a 5-number window using the Stream API. Spring Data `Page` is wrapped in
`PageResponse<T>` for the REST API.

---

## 11. REST API and Swagger UI

- Swagger UI: <http://localhost:8080/swagger-ui.html> (redirects to `/swagger-ui/index.html`)
- OpenAPI JSON: <http://localhost:8080/v3/api-docs>
- All endpoints are **read-only** and require an authenticated ADMIN session.

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/v1/admin/dashboard` | user counts, KVKK retention summary, average experience, field distribution, recent logins |
| GET | `/api/v1/admin/candidates?page=0&size=10&query=&field=&city=&education=&military=&minExperience=&retentionStatus=&status=` | paged/filtered CV pool |
| GET | `/api/v1/admin/candidates/{id}` | full CV detail with scores and KVKK info (masked password) |
| GET | `/api/v1/admin/logins/today?page=0&size=10` | today's user logins |
| GET | `/api/v1/admin/audits?type=&page=0&size=10` | paged audit trail with optional type filter |

Example:

```bash
# after logging in as admin in the browser, reuse the session cookie
curl -b cookies.txt "http://localhost:8080/api/v1/admin/candidates?military=DONE&minExperience=5"
```

---

## 12. Diagrams

PlantUML sources and rendered PNGs:

| Diagram | PNG | Source |
|---|---|---|
| Domain model & repositories class diagram | [`uml-class-diagram.png`](docs/uml-class-diagram.png) | [`uml-class-diagram.puml`](docs/uml-class-diagram.puml) |
| Service layer class diagram | [`uml-service-diagram.png`](docs/uml-service-diagram.png) | [`uml-service-diagram.puml`](docs/uml-service-diagram.puml) |
| Patterns class diagram (Strategy, Builder, Template Method) | [`uml-patterns-diagram.png`](docs/uml-patterns-diagram.png) | [`uml-patterns-diagram.puml`](docs/uml-patterns-diagram.puml) |
| Layered architecture | [`uml-layer-architecture.png`](docs/uml-layer-architecture.png) | [`uml-layer-architecture.puml`](docs/uml-layer-architecture.puml) |
| Registration & KVKK sequence | [`uml-sequence-register.png`](docs/uml-sequence-register.png) | [`uml-sequence-register.puml`](docs/uml-sequence-register.puml) |
| Database EER diagram | [`eer-diagram.png`](docs/eer-diagram.png) | [`eer-diagram.puml`](docs/eer-diagram.puml) |

Re-render with PlantUML:

```bash
java -jar plantuml.jar -tpng -charset UTF-8 docs/*.puml
```

---

## 13. Tests

```bash
mvn test
```

| Test class | What it proves |
|---|---|
| `AuthAndCvUserIntegrationTest` | registration requires KVKK consent, hashes password (BCrypt), computes retention date and writes DB + CSV without secrets; duplicate username/email rejected; 3 failed logins block and HR unlock restores; login resets attempts; profile update changes fields and retention, writes audit; duplicate email/invalid graduation year rejected; retention renewal extends expired CV; specification filters (paging, military + min experience, ACTIVE/EXPIRING/EXPIRED, text, field, city, education, status) |
| `CvScoreAndDocumentIntegrationTest` | full profile scores 100/100; sparse + expired CV loses points and lists missing items; retention status boundaries (31/30/0/-1 days); text CV content and file name; Builder handles sections and empty values |
| `ReportingIntegrationTest` | HR dashboard (user counts, 3/1/1 retention split, average 4.0, field distribution, recent users/logins); audit trail paging/filter; today's user logins exclude HR events; recent activity; CSV exporter headers and no passwords; CV detail scores, masked password, retention days |
| `WebSecurityIntegrationTest` | public login/register; user login redirect + dashboard/CV preview + admin/API 403; text CV download; admin login dashboard/API/CV pool/detail/audits; 3 wrong passwords → `/login?locked=1`; anonymous API → 401 |

Test profile (`src/test/resources/application-test.yml`) uses H2 in-memory, `create-drop`, seed
disabled, and writes CSV/logs under `target/`.

---

## 14. Notes and limitations

- Single-organisation demo: the first HR admin owns the CV pool (`admin_id` FK). Multi-company
  membership is out of scope.
- Users self-register and edit their own CVs; HR reads/filters/unlocks and exports, but does not edit
  user CV content.
- Login lock applies to user accounts (the requirement is about users); admin accounts log failures
  but are not auto-blocked to avoid locking the only HR administrator.
- KVKK retention is a simple date-based flag, not a deletion engine: expired CVs remain in the
  database and are flagged; users renew from their dashboard. There is no scheduler and no automatic
  anonymisation.
- CV scoring is heuristic (weights and section presence); it is a demonstration of Strategy, not a
  hiring decision system.
- H2 console and demo credentials are for local/course use only; change them or disable seeding
  (`app.seed.enabled=false`) for a real deployment.
- The service layer returns DTO read models; entities are mapped inside transactions with
  `ViewMapper` to avoid lazy-loading leaks (`spring.jpa.open-in-view=false`).
- The CSV file is an append-only registration snapshot for the I/O requirement; the database remains
  the source of truth.

---

## 15. License

MIT — see [LICENSE](../LICENSE).
