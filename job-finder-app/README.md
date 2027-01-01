# PatikaJobs — Job Board / Job Finder Application

A Spring Boot job finder project built for the Patika Java course requirements: role-based access
(ADMIN → company, JOB_SEEKER → job seeker), layered architecture, Spring Data JPA with
`@OneToMany` / `@ManyToOne`, Spring Security with BCrypt, 3-attempt login lock, candidate pool with
database filtering, job postings with requirements, a match score, applications, audit logging,
database + CSV file persistence, paging, Swagger UI, UML/EER diagrams, and a custom Thymeleaf +
Bootstrap 5 + jQuery front end.

The UI is in Turkish; all code, comments, documentation, and commit messages are in English.

![Company dashboard](docs/screenshots/08-admin-dashboard.png)

---

## 1. Quick start

### Requirements

- JDK 17 or newer (developed and tested with JDK 21)
- Maven 3.9+ (or run from IntelliJ IDEA)

### Run with H2 (default, file database)

```bash
cd job-finder-app
mvn spring-boot:run
```

Or build the jar once and run it:

```bash
mvn clean package
java -jar target/job-finder-app-1.0.0.jar
```

Open <http://localhost:8080>. The other two projects in this repository also use port 8080; to run
them at the same time start this one with `--server.port=8082` or
`mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=8082`.

| Account | Username | Password | Role |
|---|---|---|---|
| Company administrator | `admin` | `Admin123!` | ADMIN |
| Job seeker (Ayşe) | `ayse` | `Seeker123!` | JOB_SEEKER |
| Job seeker (Mehmet) | `mehmet` | `Seeker123!` | JOB_SEEKER |
| Job seeker (Zeynep) | `zeynep` | `Seeker123!` | JOB_SEEKER |
| Job seeker (Can) | `can` | `Seeker123!` | JOB_SEEKER |
| Job seeker (Deniz) | `deniz` | `Seeker123!` | JOB_SEEKER |

The database starts with demo data on an empty database: 1 company admin, 5 job seekers with full
profiles, 7 job postings (6 open, 1 closed), 6 applications (pending, reviewing, accepted, rejected
examples) and login history. Delete `data/jobdb.mv.db` (and `logs/`) to reset the demo.

### Run with PostgreSQL (optional profile)

```bash
docker compose up -d
mvn spring-boot:run -Dspring-boot.run.profiles=postgres
# or: java -jar target/job-finder-app-1.0.0.jar --spring.profiles.active=postgres
```

Defaults: `jdbc:postgresql://localhost:5432/jobdb`, user `job`, password `job` (override with
`DB_URL`, `DB_USERNAME`, `DB_PASSWORD` environment variables). Schema is created by Hibernate
(`ddl-auto=update`).

### H2 console (development only)

<http://localhost:8080/h2-console> — JDBC URL `jdbc:h2:file:./data/jobdb`, user `sa`, empty password.
It is enabled only in the default profile and should be disabled in production
(`spring.h2.console.enabled=false`).

### Tests

```bash
mvn test
```

25 integration tests cover registration, BCrypt, CSV persistence, 3-attempt lock/unlock, profile
updates, candidate filters (including "military DONE + 5 years experience"), paging, posting
creation/update/close/reopen, match scores, job board filters, application lifecycle, status
transitions, dashboard aggregations, CSV exports, audit trail and MockMvc security flows.

---

## 2. Screens in 5 minutes

1. **Login** as `ayse` (click the demo credential box to fill the form).
2. **Dashboard**: profile summary, active applications, recommended jobs with match scores.
3. Open **İş İlanları**: filter by keyword, field, city, employment type; tick **Sadece bana uygun
   ilanlar** to see only postings that satisfy field, experience, education, city and military rules.
4. Open a posting: see matched/missing requirements and the score ring; apply with an optional cover
   letter or view the existing application status.
5. Open **Başvurularım**: filter by status; withdraw an active application.
6. Open **Profilim**: update personal, career and experience fields; password is shown masked.
7. Log out, log in as `admin`: **Şirket Paneli** shows candidate count, open postings, applications,
   today's logins, field distribution, recent postings/applications/candidates.
8. **Aday Havuzu**: filter by search text, field, city, education, military status, minimum
   experience and account status. Example: `Askerlik: Yapıldı` + `Min. deneyim: 5` returns Ayşe.
   Open a candidate detail to see full profile, applications and login history.
9. **İlanlar**: create, edit, close/reopen postings; open a posting to review applications and change
   their status (reviewing / accepted / rejected).
10. **Başvurular**: all applications with status and posting filters; **Denetim Kayıtları** shows
    the audit trail; CSV export buttons download current database state.
11. **Lock test**: log out and try a job seeker account with a wrong password 3 times → account is
    blocked; as admin unlock it from the candidate detail page.
12. Open **API Dokümantasyonu** in the admin sidebar (Swagger UI) while logged in as admin.

Screenshots of every screen are in [`docs/screenshots/`](docs/screenshots/).

---

## 3. Course requirements → implementation

| Requirement | Where it is implemented |
|---|---|
| Front end with Thymeleaf / React / Angular | Thymeleaf 3 + custom HTML5/CSS3, Bootstrap 5.3, jQuery 3.7 (all assets vendored for offline use) |
| At least 2 roles | `Role` enum: `ADMIN` (Şirket), `JOB_SEEKER` (İş Arayan); `/admin/**` vs `/seeker/**` in `SecurityConfig` |
| Data saved to database (H2/PostgreSQL/MySQL) | H2 file database by default (`./data/jobdb`), PostgreSQL profile + `docker-compose.yml` |
| Services layer | `AuthService`, `JobSeekerService`, `JobPostingService`, `JobApplicationService`, `JobMatchService`, `DashboardService`, `AuditService` |
| Layered architecture (Spring Boot) | `web` → `security` → `service` → `repository` → `domain`, DTO/ViewMapper between web and entities |
| Lombok, Swagger UI and other libraries | Lombok (`@Getter`, `@SuperBuilder`, …), springdoc-openapi 2.8.17 (Swagger UI), Spring Security, Validation, Spring Data JPA |
| Custom front-end design | `static/css/app.css` design system (teal/amber palette, custom auth pages, job cards, match rings, responsive sidebar) |
| OOP: interface, abstract, inheritance | `JobMatchRule` (interface) with 5 rule implementations; `AbstractCsvExporter<T>` → 3 exporters; `BaseEntity` → entities; `FileStorageService` → `CsvFileStorageService` |
| Stream API | `JobMatchService` (rule aggregation), `DashboardService` (field distribution), `JobPostingSpecifications.suitableFor` (acceptable education levels), `PagingUtils`, `CsvFileStorageService`, `PageLinks` |
| Optional | Repository return types, `AccountUserDetailsService.loadUserByUsername(...).or(...)`, `findByPostingAndApplicant(...)` |
| enum | `Role`, `AccountStatus`, `JobField`, `City`, `EducationLevel`, `MilitaryStatus`, `EmploymentType`, `PostingStatus`, `ApplicationStatus`, `AuditEventType`, `ErrorCode` |
| Design patterns | Strategy (match rules), Template Method (CSV exporters), Specification, Factory (Spring-injected rule collection), Facade, Adapter, Builder, Observer, Repository, DTO/Mapper, Singleton — see §5 |
| Clean code / SOLID | Small cohesive services, constructor injection, validation before mutation, exception hierarchy, state transitions kept on enums/entities — see §6 |
| UML diagram | [`docs/uml-class-diagram.png`](docs/uml-class-diagram.png), [`docs/uml-service-diagram.png`](docs/uml-service-diagram.png), [`docs/uml-patterns-diagram.png`](docs/uml-patterns-diagram.png), [`docs/uml-layer-architecture.png`](docs/uml-layer-architecture.png), [`docs/uml-sequence-apply.png`](docs/uml-sequence-apply.png) + `.puml` sources |
| Database EER diagram | [`docs/eer-diagram.png`](docs/eer-diagram.png) + [`docs/eer-diagram.puml`](docs/eer-diagram.puml) |
| Logging | Logback rolling files `logs/jobfinder.log` + dedicated `logs/audit.log`; every event also persisted to `audit_events` |
| Passwords masked | BCrypt hashing (`PasswordConfig`), never stored/logged in clear text; UI/API return `••••••••`; CSV contains no password material |
| Users saved to database **and** I/O file | Registration + seed append to `data/job-seekers.csv`; postings and application activity appended to `data/job-postings.csv` / `data/job-applications.csv`; admin CSV exports |
| Paging | Admin candidates, admin postings, admin applications, job seeker job board, seeker applications, admin audits; sizes 5/10/20/50 |
| Admin (1) – User (N) relation | `Admin @OneToMany jobSeekers`, `JobSeeker @ManyToOne admin` (`admin_id` FK); admin queries use explicit `INNER JOIN` in JPQL and Specification joins |
| Register / Login with Spring Security | `/register` creates a job seeker with BCrypt password; `/login` form login + custom success/failure handlers |
| 3 login attempts then block | `AuthService.recordFailedLogin` + `LoginFailureHandler`; status `BLOCKED` → `isAccountNonLocked() == false`; admin can unlock |
| Job seeker profile screen | `/seeker/profile` (and full registration form): first/last name, phone, city, field, experience years, education, military status, skills, work experience, about |
| Company accesses registered people and filters in DB | `/admin/candidates` with `Specification` filters: text, field, city, education, military status, minimum experience, account status + paging; e.g. `military=DONE&minExperience=5` |
| Job requirements page with filters | `/seeker/jobs`: open postings with field, city, employment type, keyword and “suitable for me” filters; each card shows a match score; job detail lists requirements and missing items |
| Every operation logged | `AuditService` DB rows + `AUDIT` logger file: registration, login success/failure/block, admin login, profile update, unlock, posting created/updated/closed/reopened, application submitted/status changed/withdrawn, exports |

---

## 4. Architecture

```
web (Thymeleaf controllers + REST API + DTOs + error handlers)
  │
security (Spring Security filter chain, UserDetails adapter, success/failure handlers)
  │
service (AuthService, JobSeekerService, JobPostingService, JobApplicationService,
         JobMatchService + match rules, DashboardService, AuditService, ViewMapper,
         CSV exporters, file storage)
  │
repository (Spring Data JPA repositories + JPQL queries + Specifications, paging, locks)
  │
domain (JPA entities, enums, BaseEntity)
```

Supporting infrastructure:

- `config/` — `SecurityConfig`, `PasswordConfig`, `OpenApiConfig`, `TimeZoneConfig`, `DataInitializer`
- `service/match/` — `JobMatchRule` strategies and `MatchResult`
- `service/export/` — CSV exporters using Template Method
- `service/event/` — post-commit file persistence listener (Observer pattern)
- `util/` — `MoneyFormatter` (tr-TR currency), `MaskingUtils`, `PagingUtils`, `PageLinks`
- `src/main/resources/templates/` — Thymeleaf views (`auth`, `seeker`, `admin`, fragments, error pages)
- `src/main/resources/static/` — custom CSS, jQuery helpers, vendored Bootstrap 5.3.8 / Bootstrap Icons 1.13.1 / jQuery 3.7.1 / Inter font

### Package structure

```
com.patika.jobfinder
├── JobFinderApplication.java
├── config/            SecurityConfig, PasswordConfig, OpenApiConfig, TimeZoneConfig, DataInitializer
├── domain/            BaseEntity, Admin, JobSeeker, JobPosting, JobApplication, AuditEvent
│   └── enums/         Role, AccountStatus, JobField, City, EducationLevel, MilitaryStatus,
│                      EmploymentType, PostingStatus, ApplicationStatus, AuditEventType
├── dto/               form requests + read models (JobSeekerSummary, JobPostingView, JobApplicationView, ...)
├── exception/         BusinessException hierarchy + ErrorCode
├── repository/        AdminRepository, JobSeekerRepository, JobPostingRepository, JobApplicationRepository,
│                      AuditEventRepository, JobSeekerSpecifications, JobPostingSpecifications,
│                      JobApplicationSpecifications
├── security/          AccountUserDetails, AccountUserDetailsService, success/failure handlers
├── service/           AuthService, JobSeekerService, JobPostingService, JobApplicationService,
│                      JobMatchService, DashboardService, AuditService, ViewMapper, FileStorageService,
│                      CsvFileStorageService, ApplicationReferenceGenerator
│   ├── command/       RegisterCommand, ProfileUpdateCommand, JobPostingCommand
│   ├── event/         JobSeekerRegisteredEvent, JobPostingChangedEvent, ApplicationChangedEvent,
│   │                  FilePersistenceListener
│   ├── export/        AbstractCsvExporter, JobSeekerCsvExporter, JobPostingCsvExporter, JobApplicationCsvExporter
│   ├── match/         JobMatchRule, Field/Experience/Education/City/Military rules, MatchResult
│   └── result/        LoginOutcome
├── util/              MoneyFormatter, MaskingUtils, PagingUtils, PageLinks
└── web/               AuthController, HomeController, SeekerController, AdminController, GlobalModelAttributes
    ├── api/           AdminApiController, ApiError
    └── exception/     GlobalExceptionHandler (MVC pages), ApiExceptionHandler (REST)
```

---

## 5. Design patterns

| Pattern | Implementation | Why |
|---|---|---|
| **Strategy** | `JobMatchRule` + `FieldMatchRule` (35), `ExperienceMatchRule` (25), `EducationMatchRule` (15), `CityMatchRule` (15), `MilitaryMatchRule` (10) | Each matching criterion is isolated with its own weight and requirement label |
| **Factory / Registry** | Spring injects all `JobMatchRule` beans into `JobMatchService`; constructor sorts them by weight | Adding a new criterion needs no change in the calculator |
| **Template Method** | `AbstractCsvExporter<T>.export()` writes the header and rows; subclasses provide `header()`/`row()`/`escape()` | CSV format logic is shared across seekers, postings and applications |
| **Specification** | `JobSeekerSpecifications`, `JobPostingSpecifications`, `JobApplicationSpecifications` with `JpaSpecificationExecutor` | Dynamic, composable database filters (including “suitable for seeker”) |
| **Facade** | `JobApplicationService` hides posting lock, seeker lock, duplicate check, reference generation, persistence, audit and event publishing | Controllers call one method per use case |
| **Adapter** | `AccountUserDetails.fromAdmin/fromJobSeeker` adapts domain entities to Spring Security `UserDetails` | Domain stays independent of the security framework |
| **Builder** | Lombok `@SuperBuilder` on entities, static factories for commands | Readable object construction |
| **Observer** | Spring `ApplicationEventPublisher` → `FilePersistenceListener` (`@TransactionalEventListener(AFTER_COMMIT)`) | CSV I/O runs only after the DB transaction commits |
| **Repository** | Spring Data JPA repositories | Persistence abstraction, derived queries + JPQL + paging |
| **DTO / Mapper** | `ViewMapper` converts entities to read models | No entity leaks to views/API; masked password field |
| **Singleton** | All `@Service`/`@Component` beans are singleton-scoped by Spring | Stateless services |

Other design choices: pessimistic row locks (`PESSIMISTIC_WRITE`) on postings, seekers and
applications; `@Version` optimistic locks on `JobSeeker`, `JobPosting`, `JobApplication`; state
transitions enforced by `PostingStatus`/`JobPosting.close()/reopen()` and
`ApplicationStatus.canTransitionTo`/`JobApplication.changeStatus()`; unique constraint on
(posting, applicant) prevents duplicate applications.

---

## 6. OOP, SOLID and clean code notes

- **Encapsulation**: entities expose behaviour (`JobSeeker.getFullName()`, `JobPosting.close()`,
  `JobApplication.withdraw()`), enums carry labels and rules (`EducationLevel.isAtLeast`,
  `MilitaryStatus.satisfiesRequirement`, `ApplicationStatus.canTransitionTo`).
- **Single responsibility**: `AuthService` (registration/login rules), `JobSeekerService` (profile
  + candidate pool), `JobPostingService` (posting management + job board), `JobApplicationService`
  (application workflow), `JobMatchService` (matching), `Payroll`-like reporting via
  `DashboardService`, `AuditService` (audit persistence + log), exporters (CSV formatting).
- **Open/closed**: new match criterion = new `JobMatchRule` bean; new export = new
  `AbstractCsvExporter` subclass; services and controllers stay untouched.
- **Liskov**: all match rules share the same `matches(seeker, posting)` contract; all exporters
  share `export(Writer, List<T>)`.
- **Interface segregation**: `JobMatchRule` only exposes weight, match check and label;
  `FileStorageService` only file operations.
- **Dependency inversion**: controllers depend on services, services on repository interfaces;
  constructor injection everywhere; no field injection, no static service locators.
- **Optional** is used instead of `null` checks for lookups (`AccountUserDetailsService`,
  repositories, `findByPostingAndApplicant`).
- **Stream API** is used for rule aggregation, dashboard field distribution, salary/experience
  grouping, acceptable education levels, filters and CSV generation.
- **Enums** are persisted as strings (`@Enumerated(EnumType.STRING)`) and used as map keys/filters.
- **Error handling**: `BusinessException` → `DuplicateResourceException`, `ResourceNotFoundException`;
  MVC controllers show Turkish flash messages or re-render the form with an error; REST advice returns
  JSON errors; MVC advice renders `error/403`, `error/404`, `error/500`.
- **Validation**: Jakarta Validation on DTOs (`@NotBlank`, `@Email`, `@Pattern`, `@DecimalMin`,
  `@Digits`, `@Min`, `@Max`) plus service-level guards (salary range, date/status rules, duplicate
  email, duplicate application, blocked accounts).
- **Clean code**: small methods with intent-revealing names, no duplicated business rules, constants
  for limits (`AuthService.MAX_LOGIN_ATTEMPTS`), Turkish UI messages centralized in services/policies.

---

## 7. Database and EER

![EER diagram](docs/eer-diagram.png)

- `admins` 1 — N `job_seekers` via `job_seekers.admin_id` (`Admin.jobSeekers` `@OneToMany`,
  `JobSeeker.admin` `@ManyToOne`, lazy fetch, non-null FK).
- `admins` 1 — N `job_postings` via `job_postings.company_id` (company publishes postings).
- `job_seekers` 1 — N `job_applications` via `applicant_id`.
- `job_postings` 1 — N `job_applications` via `posting_id`; unique constraint
  `uk_application_posting_seeker (posting_id, applicant_id)`.
- `admins` 0..1 — N `job_applications` via nullable `reviewed_by_id` (who reviewed the application).
- `job_seekers` 0..1 — N `audit_events` via nullable `job_seeker_id` (admin events have no seeker).
- Unique constraints: `admins.username`, `admins.email`, `job_seekers.username`, `job_seekers.email`,
  `job_postings` no unique title (same company may post similar titles), `job_applications.reference_no`.
- Indexes: `job_seekers(admin_id)`, `job_seekers(username)`, `job_seekers(field)`, `job_seekers(city)`,
  `job_postings(company_id)`, `job_postings(status)`, `job_postings(field)`, `job_postings(city)`,
  `job_applications(posting_id)`, `job_applications(applicant_id)`, `job_applications(status)`,
  `audit_events(type, created_at)`, `audit_events(job_seeker_id)`.
- Money columns are `DECIMAL(19,2)` (`BigDecimal`), never floating point.
- Seed data (only when the database is empty) creates the demo accounts, 5 job seekers, 7 postings,
  6 applications and login history, and writes the same rows to the CSV files.

### Match score

`JobMatchService` combines five rules with fixed weights that add up to 100:

| Rule | Weight | Condition |
|---|---|---|
| Field | 35 | seeker field equals posting field |
| Experience | 25 | seeker experience ≥ minimum experience |
| Education | 15 | seeker education ≥ required education |
| City | 15 | seeker city equals posting city |
| Military | 10 | posting does not require military service, or seeker status is DONE/EXEMPT |

`MatchResult.suitable` is true only when all five rules match. The “Sadece bana uygun ilanlar”
filter uses a JPA Specification with the same conditions (status OPEN, field, city, experience,
acceptable education levels, military rule), so filtering and scoring agree with each other.

---

## 8. Security

- **Spring Security 6** form login on `/login`, logout on `POST /logout`, CSRF enabled for all
  forms, session fixation protection, `JSESSIONID` invalidation on logout.
- **BCrypt** password hashing (`PasswordConfig`); password hashes are never returned by DTOs or
  written to CSV/logs. Profile screens show `••••••••` and explain that the password is
  BCrypt-hashed.
- **Roles**: `/seeker/**` requires `ROLE_JOB_SEEKER`; `/admin/**` and `/api/**` require
  `ROLE_ADMIN`; other pages require authentication. Login page, register page, static assets,
  Swagger UI and H2 console are public (H2 console is development-only).
- **3-attempt rule**: wrong password → `LoginFailureHandler` calls `AuthService.recordFailedLogin`;
  counter and `accountStatus` are updated atomically; the third failure sets `BLOCKED`; subsequent
  logins show the blocked message. `AccountUserDetails.isAccountNonLocked()` enforces the block at
  authentication time. Admin can unlock from the candidate detail page (audited as
  `JOB_SEEKER_UNLOCKED`). Admin accounts are not locked by this seeker rule.
- **API security**: unauthenticated `/api/**` returns `401`; non-admin returns `403`.
  Swagger UI is public for documentation, but `Try it out` calls require an authenticated admin
  session in the same browser.
- **Headers**: `X-Frame-Options: SAMEORIGIN` for the H2 console, CSRF ignored only for
  `/h2-console/**`.

---

## 9. Logging, audit and file I/O

- `logs/jobfinder.log` — application log, rolling by day/size (Logback, `logback-spring.xml`).
- `logs/audit.log` — dedicated `AUDIT` logger: one structured line per business event with type,
  actor, seeker id, reference, IP, message.
- `audit_events` table — the same events persisted for the company UI:
  `REGISTER`, `LOGIN_SUCCESS`, `LOGIN_FAILED`, `LOGIN_BLOCKED`, `ADMIN_LOGIN`, `PROFILE_UPDATED`,
  `JOB_SEEKER_UNLOCKED`, `POSTING_CREATED`, `POSTING_UPDATED`, `POSTING_CLOSED`, `POSTING_REOPENED`,
  `APPLICATION_SUBMITTED`, `APPLICATION_STATUS_CHANGED`, `APPLICATION_WITHDRAWN`, `EXPORT`.
- **Sensitive data masking**: emails in audit messages are masked (`a***@domain`), phone numbers are
  masked (`***2233`), passwords are never logged, IPs are stored for login/audit traceability.
- **CSV files** (UTF-8):
  - `data/job-seekers.csv` — appended on registration and seed; fields:
    `created_at,id,username,first_name,last_name,email,phone,city,field,experience_years,education_level,military_status,status`
    — no password column.
  - `data/job-postings.csv` — append-only posting activity log (`occurred_at,...,status,salary_min,salary_max`).
  - `data/job-applications.csv` — append-only application activity log
    (`occurred_at,reference_no,posting_title,applicant_username,status,cover_letter`); a new row is
    appended for each submission, status change and withdrawal.
  - Admin export endpoints stream the **current database state** with a UTF-8 BOM for Excel:
    `GET /admin/export/candidates.csv`, `GET /admin/export/postings.csv`,
    `GET /admin/export/applications.csv` (audited as `EXPORT`).
  - `FileStorageService.readJobSeekerRecords()` / `readJobPostingRecords()` /
    `readApplicationRecords()` provide the file input side and are covered by tests.
  - Seed data is also written to the CSV files, so the I/O files are populated on first run.
- File writes are best-effort after commit: an I/O error is logged and never rolls back a job board
  transaction.

---

## 10. Paging

| Page | Endpoint | Notes |
|---|---|---|
| Job seeker job board | `GET /seeker/jobs` | keyword, field, city, employment type, suitable-only, sizes 5/10/20/50 |
| Seeker applications | `GET /seeker/applications` | status filter, sizes 5/10/20/50 |
| Admin candidates | `GET /admin/candidates` | text, field, city, education, military, min experience, status, sizes 5/10/20/50 |
| Admin postings | `GET /admin/postings` | text, field, city, employment type, status, sizes 5/10/20/50 |
| Admin applications | `GET /admin/applications` | status + posting filters, sizes 5/10/20/50 |
| Admin audits | `GET /admin/audits` | event type filter, sizes 5/10/20/50 |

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
| GET | `/api/v1/admin/dashboard` | candidate count, open postings, applications, today's logins, field distribution |
| GET | `/api/v1/admin/candidates?page=0&size=10&query=&field=&city=&education=&military=&minExperience=&status=` | paged/filtered candidate pool |
| GET | `/api/v1/admin/candidates/{id}` | candidate detail (masked password) |
| GET | `/api/v1/admin/candidates/{id}/applications?page=0&size=10&status=` | paged applications for one candidate |
| GET | `/api/v1/admin/postings?page=0&size=10&query=&field=&city=&employmentType=&status=` | paged/filtered postings |
| GET | `/api/v1/admin/postings/{id}` | posting detail |
| GET | `/api/v1/admin/applications?page=0&size=10&status=&postingId=` | paged applications with filters |
| GET | `/api/v1/admin/logins/today?page=0&size=10` | today's job seeker logins |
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
| Match rules & CSV exporters class diagram | [`uml-patterns-diagram.png`](docs/uml-patterns-diagram.png) | [`uml-patterns-diagram.puml`](docs/uml-patterns-diagram.puml) |
| Layered architecture | [`uml-layer-architecture.png`](docs/uml-layer-architecture.png) | [`uml-layer-architecture.puml`](docs/uml-layer-architecture.puml) |
| Apply to job sequence | [`uml-sequence-apply.png`](docs/uml-sequence-apply.png) | [`uml-sequence-apply.puml`](docs/uml-sequence-apply.puml) |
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
| `AuthAndJobSeekerIntegrationTest` | registration hashes password (BCrypt) and writes DB + CSV without secrets; duplicate username/email rejected; 3 failed logins block and admin unlock restores; login resets attempts; profile update changes fields and audits; duplicate email/invalid experience rejected; specification filters (paging, field, city, education, military + min experience, status) |
| `JobPostingIntegrationTest` | create posting saves DB + audit + CSV; salary range, required fields validated; update/close/reopen audited; open board filters by keyword/field/city/type; match scores (100/85/65/75); suitable-only filter; recommended order |
| `JobApplicationIntegrationTest` | apply creates PENDING + audit + CSV; duplicate/closed/blocked rejected; withdraw only by owner and only while active; admin status transitions (reviewing → accepted; final states locked); paging and filters; match score on application views |
| `ReportingIntegrationTest` | admin/seeker dashboards (counts, field distribution, recommended jobs); audit trail paging/filter; today's seeker logins; CSV exporter headers, Turkish characters and no passwords; file append line counts |
| `WebSecurityIntegrationTest` | public login/register; seeker login redirect + seeker pages + admin/API 403; admin login dashboard/API/candidates/postings/applications/audits; 3 wrong passwords → `/login?locked=1`; anonymous API → 401 |

Test profile (`src/test/resources/application-test.yml`) uses H2 in-memory, `create-drop`, seed
disabled, and writes CSV/logs under `target/`.

---

## 14. Notes and limitations

- Single-company demo: the first company admin owns the candidate pool and all postings. Job seekers
  are registered under that company (`admin_id` FK) and can browse all open postings. Multi-company
  membership is out of scope.
- Job seekers self-register with a complete profile; company admins filter the candidate pool but do
  not edit seeker profiles. Salary/experience values are self-reported in this demo.
- Login lock applies to job seeker accounts (the requirement is about users); admin accounts log
  failures but are not auto-blocked to avoid locking the only company administrator.
- Match scoring uses fixed weights and simple rules; there is no CV parsing or semantic matching.
- One application per seeker per posting; applications can be withdrawn only while PENDING or
  REVIEWING; company status changes are limited to REVIEWING, ACCEPTED and REJECTED.
- H2 console and demo credentials are for local/course use only; change them or disable seeding
  (`app.seed.enabled=false`) for a real deployment.
- The service layer returns DTO read models; entities are mapped inside transactions with
  `ViewMapper` to avoid lazy-loading leaks (`spring.jpa.open-in-view=false`).
- CSV files are append-only activity snapshots for the I/O requirement; the database remains the
  source of truth.

---

## 15. License

MIT — see [LICENSE](../LICENSE).
