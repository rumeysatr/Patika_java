# PatikaHR — Human Resources Management Application

A Spring Boot human resources project built for the Patika Java course requirements: role-based access
(ADMIN → human resources, EMPLOYEE → employees), layered architecture, Spring Data JPA with
`@OneToMany` / `@ManyToOne`, Spring Security with BCrypt, 3-attempt login lock, employee records,
salary reports, leave requests and approvals, audit logging, database + CSV file persistence, paging,
Swagger UI, UML/EER diagrams, and a custom Thymeleaf + Bootstrap 5 + jQuery front end.

The UI is in Turkish; all code, comments, documentation, and commit messages are in English.

![HR dashboard](docs/screenshots/07-admin-dashboard.png)

---

## 1. Quick start

### Requirements

- JDK 17 or newer (developed and tested with JDK 21)
- Maven 3.9+ (or run from IntelliJ IDEA)

### Run with H2 (default, file database)

```bash
cd hr-management-app
mvn spring-boot:run
```

Or build the jar once and run it:

```bash
mvn clean package
java -jar target/hr-management-app-1.0.0.jar
```

Open <http://localhost:8080>. The ATM project in this repository also uses port 8080; if it is running
at the same time, start this one with `--server.port=8081` or `mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=8081`.

| Account | Username | Password | Role |
|---|---|---|---|
| HR administrator | `admin` | `Admin123!` | ADMIN |
| Employee (Elif) | `elif` | `Employee123!` | EMPLOYEE |
| Employee (Mert) | `mert` | `Employee123!` | EMPLOYEE |
| Employee (Zeynep) | `zeynep` | `Employee123!` | EMPLOYEE |
| Employee (Can) | `can` | `Employee123!` | EMPLOYEE |
| Employee (Deniz) | `deniz` | `Employee123!` | EMPLOYEE |

The database starts with demo data on an empty database: 1 HR admin, 5 employees, 5 leave requests
(approved, pending and rejected examples), login history, and 265.000,00 ₺ monthly payroll. Delete
`data/hrdb.mv.db` (and `logs/`) to reset the demo.

### Run with PostgreSQL (optional profile)

```bash
docker compose up -d
mvn spring-boot:run -Dspring-boot.run.profiles=postgres
# or: java -jar target/hr-management-app-1.0.0.jar --spring.profiles.active=postgres
```

Defaults: `jdbc:postgresql://localhost:5432/hrdb`, user `hr`, password `hr` (override with
`DB_URL`, `DB_USERNAME`, `DB_PASSWORD` environment variables). Schema is created by Hibernate
(`ddl-auto=update`).

### H2 console (development only)

<http://localhost:8080/h2-console> — JDBC URL `jdbc:h2:file:./data/hrdb`, user `sa`, empty password.
It is enabled only in the default profile and should be disabled in production
(`spring.h2.console.enabled=false`).

### Tests

```bash
mvn test
```

24 integration tests cover registration, BCrypt hashing, CSV persistence, 3-attempt lock/unlock,
employee updates and salary audits, specification-based filtering and paging, leave policies,
overlaps, cancellations, approvals/rejections, payroll aggregations, audit trail, CSV exports and
MockMvc security flows.

---

## 2. Screens in 5 minutes

1. **Login** as `elif` (click the demo credential box to fill the form).
2. **Employee dashboard**: salary, leave summary, recent leave requests; open **İzin Talebi**, pick a
   type and future dates, watch the working-day preview and submit.
3. Open **İzin Taleplerim**: see status badges; cancel a pending request if you created one.
4. Open **Profilim**: password is shown masked (`••••••••`).
5. Log out, log in as `admin`: **İK Paneli** shows employee count, monthly payroll, pending leaves,
   today's leaves and the department payroll chart.
6. **Çalışanlar**: search, filter by department/status, page through results, open a detail page,
   **Düzenle** and change salary/position/department; changes are audited.
7. **İzin Talepleri**: approve or reject a pending request; **Bugün İzinde** lists approved leaves
   covering today.
8. **Maaş Raporu**: total/average/min/max salary, department breakdown, top earners and full table.
9. **Denetim Kayıtları**: filter audit events; **CSV İndir** buttons export current DB state.
10. **Lock test**: log out and try an employee account with a wrong password 3 times → account is
    blocked; as admin unlock it from the employee detail page.
11. Open **API Dokümantasyonu** in the admin sidebar (Swagger UI) while logged in as admin.

Screenshots of every screen are in [`docs/screenshots/`](docs/screenshots/).

---

## 3. Course requirements → implementation

| Requirement | Where it is implemented |
|---|---|
| Front end with Thymeleaf / React / Angular | Thymeleaf 3 + custom HTML5/CSS3, Bootstrap 5.3, jQuery 3.7 (all assets vendored for offline use) |
| At least 2 roles | `Role` enum: `ADMIN` (İnsan Kaynakları), `EMPLOYEE` (Çalışan); `/admin/**` vs `/employee/**` in `SecurityConfig` |
| Data saved to database (H2/PostgreSQL/MySQL) | H2 file database by default (`./data/hrdb`), PostgreSQL profile + `docker-compose.yml` |
| Services layer | `AuthService`, `EmployeeService`, `LeaveService`, `PayrollService`, `DashboardService`, `AuditService`, leave policies, CSV exporters |
| Layered architecture (Spring Boot) | `web` → `security` → `service` → `repository` → `domain`, DTO/ViewMapper between web and entities |
| Lombok, Swagger UI and other libraries | Lombok (`@Getter`, `@SuperBuilder`, …), springdoc-openapi 2.8.17 (Swagger UI), Spring Security, Validation, Spring Data JPA |
| Custom front-end design | `static/css/app.css` design system (indigo/coral palette, custom auth pages, responsive sidebar), not default Bootstrap |
| OOP: interface, abstract, inheritance | `LeavePolicy` (interface), `AbstractLeavePolicy` (abstract Template Method), 5 policy subclasses; `AbstractCsvExporter<T>` → `EmployeeCsvExporter` / `LeaveCsvExporter`; `BaseEntity` → entities; `FileStorageService` → `CsvFileStorageService` |
| Stream API | `PayrollService` (grouping, totals, averages, min/max), `LeaveService` day statistics, `WorkingDayCounter` (datesUntil), `CsvFileStorageService`, `LeavePolicyFactory`, `PageLinks` |
| Optional | Repository return types, `AccountUserDetailsService.loadUserByUsername(...).or(...)`, `LeavePolicyFactory.get(...)` |
| enum | `Role`, `AccountStatus`, `Department`, `EmploymentType`, `LeaveType`, `LeaveStatus`, `AuditEventType`, `ErrorCode` |
| Design patterns | Strategy, Template Method, Factory, Specification, Facade, Adapter, Builder, Observer (Spring events), Repository, DTO/Mapper, Singleton — see §5 |
| Clean code / SOLID | Small cohesive services, constructor injection, validation before mutation, exception hierarchy, state transitions kept on the enum/entity — see §6 |
| UML diagram | [`docs/uml-class-diagram.png`](docs/uml-class-diagram.png), [`docs/uml-service-diagram.png`](docs/uml-service-diagram.png), [`docs/uml-layer-architecture.png`](docs/uml-layer-architecture.png), [`docs/uml-sequence-leave.png`](docs/uml-sequence-leave.png) + `.puml` sources |
| Database EER diagram | [`docs/eer-diagram.png`](docs/eer-diagram.png) + [`docs/eer-diagram.puml`](docs/eer-diagram.puml) |
| Logging | Logback rolling files `logs/hr.log` + dedicated `logs/audit.log`; every event also persisted to `audit_events` |
| Passwords masked | BCrypt hashing (`PasswordConfig`), never stored/logged in clear text; UI/API return `••••••••`; CSV contains no password material |
| Users saved to database **and** I/O file | Registration + seed append to `data/employees.csv`; leave activity appended to `data/leaves.csv`; admin CSV exports |
| Paging | Admin employees (search + filters), admin leave requests (status + type), employee leave history, admin audits, today's leaves; sizes 5/10/20/50 |
| Admin (1) – User (N) relation | `Admin @OneToMany employees`, `Employee @ManyToOne admin` (`admin_id` FK); admin queries use explicit `INNER JOIN` in JPQL and Specification joins |
| Register / Login with Spring Security | `/register` creates an employee with BCrypt password; `/login` form login + custom success/failure handlers |
| 3 login attempts then block | `AuthService.recordFailedLogin` + `LoginFailureHandler`; status `BLOCKED` → `isAccountNonLocked() == false`; admin can unlock |
| HR can access every employee's information | `/admin/employees` (search/filter/paging) and `/admin/employees/{id}` (profile, salary, security, leave stats) |
| HR can see each employee's salary | Salary field on `Employee`, employee list/detail, `/admin/payroll` report, REST payroll endpoint |
| HR can see which employee is on leave on which days | Leave list with dates/status, `/admin/leaves/today`, employee detail leave history, dashboard cards |
| Every operation logged | `AuditService` DB rows + `AUDIT` logger file: registration, login success/failure/block, admin login, employee/salary updates, unlock, leave requested/approved/rejected/cancelled, exports |
| Leave request validation | Date range, no past start, working-day count, type limits (`LeavePolicy`), reason requirements, overlap check, state transitions |

---

## 4. Architecture

```
web (Thymeleaf controllers + REST API + DTOs + error handlers)
  │
security (Spring Security filter chain, UserDetails adapter, success/failure handlers)
  │
service (AuthService, EmployeeService, LeaveService, PayrollService, DashboardService,
         AuditService, ViewMapper, leave policies, CSV exporters, file storage)
  │
repository (Spring Data JPA repositories + JPQL queries + Specifications, paging, locks)
  │
domain (JPA entities, enums, BaseEntity)
```

Supporting infrastructure:

- `config/` — `SecurityConfig`, `PasswordConfig`, `OpenApiConfig`, `TimeZoneConfig`, `DataInitializer`
- `service/event/` — post-commit file persistence listener (Observer pattern)
- `service/policy/` — leave validation strategies (Strategy + Template Method + Factory)
- `service/export/` — CSV exporters using Template Method
- `util/` — `MoneyFormatter` (tr-TR currency), `MaskingUtils`, `PagingUtils`, `PageLinks`, `WorkingDayCounter`
- `src/main/resources/templates/` — Thymeleaf views (`auth`, `employee`, `admin`, fragments, error pages)
- `src/main/resources/static/` — custom CSS, jQuery helpers, vendored Bootstrap 5.3.8 / Bootstrap Icons 1.13.1 / jQuery 3.7.1 / Inter font

### Package structure

```
com.patika.hr
├── HrManagementApplication.java
├── config/            SecurityConfig, PasswordConfig, OpenApiConfig, TimeZoneConfig, DataInitializer
├── domain/            BaseEntity, Admin, Employee, LeaveRequest, AuditEvent
│   └── enums/         Role, AccountStatus, Department, EmploymentType, LeaveType, LeaveStatus, AuditEventType
├── dto/               form requests + read models (EmployeeSummary, EmployeeDetail, LeaveView, PayrollSummary, ...)
├── exception/         BusinessException hierarchy + ErrorCode
├── repository/        AdminRepository, EmployeeRepository, LeaveRequestRepository, AuditEventRepository,
│                      EmployeeSpecifications, LeaveSpecifications
├── security/          AccountUserDetails, AccountUserDetailsService, success/failure handlers
├── service/           AuthService, EmployeeService, LeaveService, PayrollService, DashboardService,
│                      AuditService, ViewMapper, FileStorageService, CsvFileStorageService
│   ├── command/       RegisterCommand, EmployeeUpdateCommand, LeaveRequestCommand
│   ├── event/         EmployeeRegisteredEvent, LeaveChangedEvent, FilePersistenceListener
│   ├── export/        AbstractCsvExporter, EmployeeCsvExporter, LeaveCsvExporter
│   ├── policy/        LeavePolicy, AbstractLeavePolicy, 5 policies, LeavePolicyFactory, LeaveValidationContext
│   └── result/        LoginOutcome
├── util/              MoneyFormatter, MaskingUtils, PagingUtils, PageLinks, WorkingDayCounter
└── web/               AuthController, HomeController, EmployeeController, AdminController, GlobalModelAttributes
    ├── api/           AdminApiController, ApiError
    └── exception/     GlobalExceptionHandler (MVC pages), ApiExceptionHandler (REST)
```

---

## 5. Design patterns

| Pattern | Implementation | Why |
|---|---|---|
| **Strategy** | `LeavePolicy` + `AnnualLeavePolicy`, `SickLeavePolicy`, `UnpaidLeavePolicy`, `ParentalLeavePolicy`, `OtherLeavePolicy` | Each leave type has its own day limit and reason rule |
| **Template Method** | `AbstractLeavePolicy.validate()` is `final`: working-day check → limit → reason → type-specific hook | Common rules are written once, type rules stay in subclasses |
| **Factory** | `LeavePolicyFactory` maps `LeaveType` → policy via `EnumMap` + Stream collector | `LeaveService` stays closed for modification when a new leave type is added |
| **Template Method** | `AbstractCsvExporter<T>.export()` writes header then rows; subclasses provide `header()`/`row()` | CSV format logic is shared and reusable |
| **Specification** | `EmployeeSpecifications` / `LeaveSpecifications` with `JpaSpecificationExecutor` | Dynamic, composable filters for search, department, status, type, today's leaves |
| **Facade** | `LeaveService` hides date validation, policy lookup, overlap check, persistence, audit and event publishing | Controllers call one method per use case |
| **Adapter** | `AccountUserDetails.fromAdmin/fromEmployee` adapts domain entities to Spring Security `UserDetails` | Domain stays independent of the security framework |
| **Builder** | Lombok `@SuperBuilder` on entities, static factories for commands | Readable object construction |
| **Observer** | Spring `ApplicationEventPublisher` → `FilePersistenceListener` (`@TransactionalEventListener(AFTER_COMMIT)`) | CSV I/O runs only after the DB transaction commits |
| **Repository** | Spring Data JPA repositories | Persistence abstraction, derived queries + JPQL + paging |
| **DTO / Mapper** | `ViewMapper` converts entities to read models | No entity leaks to views/API; masked password field |
| **Singleton** | All `@Service`/`@Component` beans are singleton-scoped by Spring | Stateless services |

Other design choices: pessimistic row locks (`PESSIMISTIC_WRITE`) on employee and leave rows,
ordered operations, `@Version` optimistic lock on `Employee`, state transitions enforced by
`LeaveStatus.canTransitionTo` and `LeaveRequest.approve/reject/cancel`, failed-attempt audits that
survive business exceptions while employee and leave state stays consistent.

---

## 6. OOP, SOLID and clean code notes

- **Encapsulation**: entities expose behaviour (`Employee.isBlocked()`, `LeaveRequest.approve()`,
  `LeaveRequest.coversDate()`), enums carry labels and transition rules (`LeaveStatus.canTransitionTo`).
- **Single responsibility**: `AuthService` (registration/login rules), `EmployeeService` (HR employee
  management), `LeaveService` (leave workflow), `PayrollService` (salary reporting), `AuditService`
  (audit persistence + log), `WorkingDayCounter` (day calculation), exporters (CSV formatting).
- **Open/closed**: new leave type = new `LeavePolicy` bean; new export = new `AbstractCsvExporter`
  subclass; `LeaveService` and controllers stay untouched.
- **Liskov**: all policies share the same `LeaveValidationContext` contract; all exporters share
  `export(Writer, List<T>)`.
- **Interface segregation**: `LeavePolicy` only `type()` and `validate()`; `FileStorageService` only
  file operations.
- **Dependency inversion**: controllers depend on services, services on repository interfaces;
  constructor injection everywhere; no field injection, no static service locators.
- **Optional** is used instead of `null` checks for lookups (`AccountUserDetailsService`,
  repositories, `LeavePolicyFactory`).
- **Stream API** is used for payroll aggregation, date ranges (`datesUntil`), filtering/mapping,
  specification composition and CSV generation.
- **Enums** are persisted as strings (`@Enumerated(EnumType.STRING)`) and used as map keys/filters.
- **Error handling**: `BusinessException` → `DuplicateResourceException`, `ResourceNotFoundException`;
  MVC controllers show Turkish flash messages or re-render the form with an error; REST advice returns
  JSON errors; MVC advice renders `error/403`, `error/404`, `error/500`.
- **Validation**: Jakarta Validation on DTOs (`@NotBlank`, `@Email`, `@Pattern`, `@DecimalMin`,
  `@Digits`, `@PastOrPresent`, `@FutureOrPresent`) plus service-level guards (working days, date order,
  overlap, email uniqueness, salary limits, leave state).
- **Clean code**: small methods with intent-revealing names, no duplicated business rules, constants
  for limits (`AuthService.MAX_LOGIN_ATTEMPTS`, policy `maxWorkingDays()`), Turkish UI messages
  centralized in services/policies.

---

## 7. Database and EER

![EER diagram](docs/eer-diagram.png)

- `admins` 1 — N `employees` via `employees.admin_id` (`Admin.employees` `@OneToMany`,
  `Employee.admin` `@ManyToOne`, lazy fetch, non-null FK).
- `employees` 1 — N `leave_requests` via `leave_requests.employee_id`.
- `admins` 0..1 — N `leave_requests` via nullable `reviewed_by_id` (who approved/rejected).
- `employees` 0..1 — N `audit_events` via nullable `employee_id` (admin events have no employee).
- Unique constraints: `admins.username`, `admins.email`, `employees.username`, `employees.email`,
  `leave_requests.reference_no`.
- Indexes: `employees(admin_id)`, `employees(username)`, `employees(department)`,
  `leave_requests(employee_id)`, `leave_requests(status)`, `leave_requests(start_date, end_date)`,
  `audit_events(type, created_at)`, `audit_events(employee_id)`.
- Money columns are `DECIMAL(19,2)` (`BigDecimal`), never floating point.
- Leave days are stored on the request for stable history; they are calculated from Monday–Friday
  working days when the request is created.
- Seed data (only when the database is empty) creates the demo accounts, 5 employees, 5 leave
  requests and login history, and writes the same rows to the CSV files.

---

## 8. Security

- **Spring Security 6** form login on `/login`, logout on `POST /logout`, CSRF enabled for all
  forms, session fixation protection, `JSESSIONID` invalidation on logout.
- **BCrypt** password hashing (`PasswordConfig`); password hashes are never returned by DTOs or
  written to CSV/logs. UI/API show `••••••••` and the profile page explains that the password is
  BCrypt-hashed.
- **Roles**: `/employee/**` requires `ROLE_EMPLOYEE`; `/admin/**` and `/api/**` require
  `ROLE_ADMIN`; other pages require authentication. Login page, register page, static assets,
  Swagger UI and H2 console are public (H2 console is development-only).
- **3-attempt rule**: wrong password → `LoginFailureHandler` calls `AuthService.recordFailedLogin`;
  counter and `accountStatus` are updated atomically; the third failure sets `BLOCKED`; subsequent
  logins show the blocked message. `AccountUserDetails.isAccountNonLocked()` enforces the block at
  authentication time. Admin can unlock from the employee detail page (audited as
  `EMPLOYEE_UNLOCKED`). Admin accounts are not locked by this employee rule.
- **API security**: unauthenticated `/api/**` returns `401`; non-admin returns `403`.
  Swagger UI is public for documentation, but `Try it out` calls require an authenticated admin
  session in the same browser.
- **Headers**: `X-Frame-Options: SAMEORIGIN` for the H2 console, CSRF ignored only for
  `/h2-console/**`.

---

## 9. Logging, audit and file I/O

- `logs/hr.log` — application log, rolling by day/size (Logback, `logback-spring.xml`).
- `logs/audit.log` — dedicated `AUDIT` logger: one structured line per business event with type,
  actor, employee id, amount, reference, IP, message.
- `audit_events` table — the same events persisted for the HR UI:
  `REGISTER`, `LOGIN_SUCCESS`, `LOGIN_FAILED`, `LOGIN_BLOCKED`, `ADMIN_LOGIN`,
  `EMPLOYEE_UPDATED`, `SALARY_UPDATED`, `EMPLOYEE_UNLOCKED`, `LEAVE_REQUESTED`,
  `LEAVE_APPROVED`, `LEAVE_REJECTED`, `LEAVE_CANCELLED`, `EXPORT`.
- **Sensitive data masking**: emails in audit messages are masked (`e***@domain`), passwords are
  never logged, IPs are stored for login/audit traceability.
- **CSV files** (UTF-8):
  - `data/employees.csv` — appended on registration and seed; fields:
    `created_at,id,username,full_name,email,department,position,employment_type,salary,hire_date,status`
    — no password column.
  - `data/leaves.csv` — append-only leave activity log; a row is added for each request and status
    change with `occurred_at,reference_no,employee_username,leave_type,start_date,end_date,days,status,reason`.
  - Admin export endpoints stream the **current database state** with a UTF-8 BOM for Excel:
    `GET /admin/export/employees.csv`, `GET /admin/export/leaves.csv` (audited as `EXPORT`).
  - `FileStorageService.readEmployeeRecords()` / `readLeaveRecords()` provide the file input side
    and are covered by tests.
  - Seed data is also written to both CSV files, so the I/O files are populated on first run.
- File writes are best-effort after commit: an I/O error is logged and never rolls back an HR
  transaction.

---

## 10. Paging

| Page | Endpoint | Notes |
|---|---|---|
| Employee leave history | `GET /employee/leaves` | filter by status, sizes 5/10/20/50 |
| Admin employees | `GET /admin/employees` | search text, department, account status, sizes 5/10/20/50 |
| Admin leave requests | `GET /admin/leaves` | status + type filters, sizes 5/10/20/50 |
| Today's leaves | `GET /admin/leaves/today` | sizes 5/10/20/50 |
| Employee detail leaves | `GET /admin/employees/{id}` | 8 per page |
| Admin audit trail | `GET /admin/audits` | event type filter, sizes 5/10/20/50 |

`PagingUtils` clamps page/size to safe values; `PageLinks` builds links and a 5-number window using
the Stream API. Spring Data `Page` is wrapped in `PageResponse<T>` for the REST API.

---

## 11. REST API and Swagger UI

- Swagger UI: <http://localhost:8080/swagger-ui.html> (redirects to `/swagger-ui/index.html`)
- OpenAPI JSON: <http://localhost:8080/v3/api-docs>
- All endpoints are **read-only** and require an authenticated ADMIN session.

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/v1/admin/dashboard` | employee counts, monthly payroll, pending leaves, today's leaves, department payroll |
| GET | `/api/v1/admin/employees?page=0&size=10&query=&department=&status=` | paged/filtered employee summaries |
| GET | `/api/v1/admin/employees/{id}` | employee detail (masked password) |
| GET | `/api/v1/admin/employees/{id}/leaves?page=0&size=10&status=` | paged leave history for one employee |
| GET | `/api/v1/admin/leaves?status=&type=&page=0&size=10` | paged leave requests with filters |
| GET | `/api/v1/admin/leaves/today?page=0&size=10` | approved leaves covering today |
| GET | `/api/v1/admin/payroll/summary` | payroll totals, average, min/max, department breakdown, top earners |
| GET | `/api/v1/admin/logins/today?page=0&size=10` | today's employee logins |
| GET | `/api/v1/admin/audits?type=&page=0&size=10` | paged audit trail with optional type filter |

Example:

```bash
# after logging in as admin in the browser, reuse the session cookie
curl -b cookies.txt http://localhost:8080/api/v1/admin/payroll/summary
```

---

## 12. Diagrams

PlantUML sources and rendered PNGs:

| Diagram | PNG | Source |
|---|---|---|
| Domain model & repositories class diagram | [`uml-class-diagram.png`](docs/uml-class-diagram.png) | [`uml-class-diagram.puml`](docs/uml-class-diagram.puml) |
| Service layer & patterns class diagram | [`uml-service-diagram.png`](docs/uml-service-diagram.png) | [`uml-service-diagram.puml`](docs/uml-service-diagram.puml) |
| Layered architecture | [`uml-layer-architecture.png`](docs/uml-layer-architecture.png) | [`uml-layer-architecture.puml`](docs/uml-layer-architecture.puml) |
| Leave request & approval sequence | [`uml-sequence-leave.png`](docs/uml-sequence-leave.png) | [`uml-sequence-leave.puml`](docs/uml-sequence-leave.puml) |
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
| `AuthAndEmployeeIntegrationTest` | registration hashes password (BCrypt) and writes DB + CSV without secrets; duplicate username/email rejected; 3 failed logins block and admin unlock restores; login resets attempts; employee update changes salary/department and writes `SALARY_UPDATED` + `EMPLOYEE_UPDATED` audits; duplicate email/future hire date rejected; specification search, department/status filters and paging |
| `LeaveServiceIntegrationTest` | working-day counter; annual leave creates PENDING request + audit + CSV row; overlap rejected; past date and weekend-only rejected; type limits and reason rules; pending cancel works, final state cannot be cancelled; admin approve/reject with reviewer and audit; today's list contains approved leave covering today; admin filters |
| `ReportingIntegrationTest` | payroll totals/averages/min/max/annual estimate/department share/top earners with Stream API; dashboard combines employee, leave and payroll data; employee detail stats; today's employee logins exclude admin events; audit paging/filter; CSV exporter headers, Turkish characters and no passwords |
| `WebSecurityIntegrationTest` | public login/register pages; employee login redirect + dashboard access + admin/API 403; admin login dashboard/API/employees/leaves/payroll; 3 wrong passwords → `/login?locked=1`; anonymous API → 401 |

Test profile (`src/test/resources/application-test.yml`) uses H2 in-memory, `create-drop`, seed
disabled, and writes CSV/logs under `target/`.

---

## 14. Notes and limitations

- Single-company demo: the first HR admin owns all employees; multi-branch or multi-tenant support is
  out of scope.
- Registration is employee self-service; salary is initialized to `0.00` and HR sets it via the edit
  screen. Hire date defaults to registration day.
- Login lock applies to employee accounts (the requirement is about employees); admin accounts log
  failures but are not auto-blocked to avoid locking the only HR administrator.
- Leave rules are kept intentionally simple and explicit: working days exclude weekends; start date
  cannot be in the past; overlapping PENDING/APPROVED requests are rejected; per-request maximums are
  30 annual, 10 sick, 60 unpaid, 120 parental and 15 other working days; sick/unpaid/other require a
  reason. There is no annual entitlement balance calculation.
- H2 console and demo credentials are for local/course use only; change them or disable seeding
  (`app.seed.enabled=false`) for a real deployment.
- The service layer returns DTO read models; entities are mapped inside transactions with
  `ViewMapper` to avoid lazy-loading leaks (`spring.jpa.open-in-view=false`).
- CSV files are append-only activity snapshots for the I/O requirement; the database remains the
  source of truth.

---

## 15. License

MIT — see [LICENSE](../LICENSE).
