# PatikaBank — ATM Banking Application

A complete Spring Boot ATM / banking project built for the Patika Java course requirements:
role-based access (ADMIN → bank, CUSTOMER → customer), layered architecture, Spring Data JPA with
`@OneToMany` / `@ManyToOne`, Spring Security with BCrypt, 3-attempt login lock, deposits,
withdrawals, transfers, audit logging, database + CSV file persistence, paging, Swagger UI,
UML/EER diagrams, and a custom Thymeleaf + Bootstrap 5 + jQuery front end.

The UI is in Turkish (the course language); all code, comments, documentation, and commit messages
are in English.

![Customer dashboard](docs/screenshots/03-customer-dashboard.png)

---

## 1. Quick start

### Requirements

- JDK 17 or newer (developed and tested with JDK 21)
- Maven 3.9+ (or run from IntelliJ IDEA)

### Run with H2 (default, file database)

```bash
cd atm-banking-app
mvn spring-boot:run
```

Or build the jar once and run it:

```bash
mvn clean package
java -jar target/atm-banking-app-1.0.0.jar
```

Open <http://localhost:8080>.

| Account | Username | Password | Role |
|---|---|---|---|
| Bank administrator | `admin` | `Admin123!` | ADMIN |
| Customer (Ayşe) | `ayse` | `Customer123!` | CUSTOMER |
| Customer (Mehmet) | `mehmet` | `Customer123!` | CUSTOMER |
| Customer (Zeynep) | `zeynep` | `Customer123!` | CUSTOMER |

The database starts with demo data on an empty database: 1 admin, 3 customers, 8 transactions and
login history. Delete `data/atmdb.mv.db` (and `logs/`) to reset the demo.

### Run with PostgreSQL (optional profile)

```bash
docker compose up -d
mvn spring-boot:run -Dspring-boot.run.profiles=postgres
# or: java -jar target/atm-banking-app-1.0.0.jar --spring.profiles.active=postgres
```

Defaults: `jdbc:postgresql://localhost:5432/atmdb`, user `atm`, password `atm` (override with
`DB_URL`, `DB_USERNAME`, `DB_PASSWORD` environment variables). The schema is created by
Hibernate (`ddl-auto=update`).

### H2 console (development only)

<http://localhost:8080/h2-console> — JDBC URL `jdbc:h2:file:./data/atmdb`, user `sa`, empty password.
It is enabled only in the default profile and should be disabled in production
(`spring.h2.console.enabled=false`).

### Tests

```bash
mvn test
```

17 integration tests cover transaction strategies, insufficient funds, transfers, registration,
BCrypt hashing, CSV persistence, 3-attempt lock/unlock, admin queries, paging, audit trail,
dashboard aggregations, and MockMvc security flows.

---

## 2. Screens in 5 minutes

1. **Login** as `ayse` (click the demo credential box to fill the form).
2. **Customer dashboard**: balance, totals, recent transactions; try **Para Yatır**, **Para Çek**
   (try more than the balance to see the validation), **Havale** to `mehmet`.
3. Open **İşlem Geçmişi**: filter by type, change page size, page through results.
4. Open **Hesap Bilgileri**: password is shown masked (`••••••••`, “BCrypt ile hashlenmiştir”).
5. Log out, log in as `admin`: **Yönetim Paneli**, **Müşteriler** (search + paging), customer detail
   (balance, masked password, transactions, login history), **Bugünkü Girişler** (today's logins),
   **Denetim Kayıtları** (audit trail with type filter), CSV export buttons.
6. **Lock test**: log out and try a customer account with a wrong password 3 times → account is
   blocked; log in as admin, open the customer and click **Blokeyi Kaldır**; the customer can log in
   again.
7. Open **API Dokümantasyonu** in the admin sidebar (Swagger UI) while logged in as admin.

Screenshots of every screen are in [`docs/screenshots/`](docs/screenshots/).

---

## 3. Course requirements → implementation

| Requirement | Where it is implemented |
|---|---|
| Front end with Thymeleaf / React / Angular | Thymeleaf 3 + custom HTML5/CSS3, Bootstrap 5.3, jQuery 3.7 (all assets vendored for offline use) |
| At least 2 roles | `Role` enum: `ADMIN` (Banka Yöneticisi), `CUSTOMER` (Müşteri); `/admin/**` vs `/customer/**` in `SecurityConfig` |
| Data saved to database (H2/PostgreSQL/MySQL) | H2 file database by default (`./data/atmdb`), PostgreSQL profile + `docker-compose.yml` |
| Services layer | `AuthService`, `BankingService`, `CustomerService`, `TransactionQueryService`, `AuditService`, `DashboardService`, transaction strategies |
| Layered architecture (Spring Boot) | `web` → `security` → `service` → `repository` → `domain`, DTO/ViewMapper between web and entities |
| Lombok, Swagger UI and other libraries | Lombok (`@Getter`, `@SuperBuilder`, …), springdoc-openapi 2.8.17 (Swagger UI), Spring Security, Validation, Spring Data JPA |
| Custom front-end design | `static/css/app.css` design system (no default Bootstrap look), responsive sidebar layout, custom login/register pages |
| OOP: interface, abstract, inheritance | `TransactionStrategy` (interface), `AbstractTransactionStrategy` (abstract, Template Method), `DepositStrategy` / `WithdrawStrategy` / `TransferStrategy` (inheritance); `BaseEntity` → entities; `FileStorageService` → `CsvFileStorageService` |
| Stream API | `DashboardService` (7-day series, grouping, max/reduce), `CustomerService.exportRecords`, `TransactionStrategyFactory`, `PageLinks.window`, `AuditService` login history |
| Optional | Repository return types, `AccountUserDetailsService.loadUserByUsername(...).or(...)`, `TransactionStrategyFactory.get(...)` |
| enum | `Role`, `AccountStatus`, `TransactionType`, `TransactionStatus`, `AuditEventType`, `ErrorCode` |
| Design patterns | Strategy, Template Method, Factory, Facade, Adapter, Builder, Observer (Spring events), Repository, DTO/Mapper, Singleton (Spring beans) — see §5 |
| Clean code / SOLID | Small cohesive services, constructor injection, no field injection, validation before mutation, exception hierarchy, no duplicated business rules — see §6 |
| UML diagram | [`docs/uml-class-diagram.png`](docs/uml-class-diagram.png), [`docs/uml-service-diagram.png`](docs/uml-service-diagram.png), [`docs/uml-layer-architecture.png`](docs/uml-layer-architecture.png), [`docs/uml-sequence-transfer.png`](docs/uml-sequence-transfer.png) + `.puml` sources |
| Database EER diagram | [`docs/eer-diagram.png`](docs/eer-diagram.png) + [`docs/eer-diagram.puml`](docs/eer-diagram.puml) |
| Logging | Logback rolling files `logs/atm.log` + dedicated `logs/audit.log`; every event also persisted to the `audit_events` table |
| Passwords masked | BCrypt hashing (`PasswordConfig`), never stored/logged in clear text; UI/API return `••••••••`; CSV contains no password material |
| Users saved to database **and** I/O file | Registration + every transaction appended to `data/customers.csv` / `data/transactions.csv` after commit; admin CSV exports |
| Paging | Customer transactions, admin customers (search), admin logins, admin audits; page sizes 5/10/20/50 |
| Admin (1) – User (N) relation | `Admin @OneToMany customers`, `Customer @ManyToOne admin` (`admin_id` FK); admin queries use explicit `INNER JOIN` in JPQL |
| Register / Login with Spring Security | `/register` creates a customer with BCrypt password; `/login` handled by Spring Security form login + custom success/failure handlers |
| 3 login attempts then block | `AuthService.recordFailedLogin` + `LoginFailureHandler`; status `BLOCKED` → `isAccountNonLocked() == false`; admin can unlock |
| Customer: deposit / withdraw / transfer | `BankingService` + `DepositStrategy` / `WithdrawStrategy` / `TransferStrategy`; balances updated atomically with pessimistic locks |
| Validation: cannot withdraw without balance | `WithdrawStrategy` / `TransferStrategy` throw `InsufficientFundsException`; failed attempt is audited and balance is untouched |
| Every operation logged | `AuditService` DB rows + `AUDIT` logger file; success **and** failure events (`*_SUCCESS`, `*_FAILED`, `LOGIN_*`) |
| Admin: track today's logged-in customers | `/admin/logins` and dashboard “Bugün Sisteme Girenler”: `AuditEventRepository.findCustomerLoginsInRange` with explicit `INNER JOIN e.customer` |
| Admin: customer information, balances (inner join hint) | `/admin/customers` and `/admin/customers/{id}`: `CustomerRepository.findAllByAdminId` / `searchByAdminId` use `INNER JOIN c.admin`; balance, status, transaction count, login history |

---

## 4. Architecture

```
web (Thymeleaf controllers + REST API + DTOs + error handlers)
  │
security (Spring Security filter chain, UserDetails adapter, success/failure handlers)
  │
service (AuthService, BankingService facade, CustomerService, TransactionQueryService,
         AuditService, DashboardService, ViewMapper, transaction strategies, file storage)
  │
repository (Spring Data JPA repositories + JPQL queries, paging, pessimistic locks)
  │
domain (JPA entities, enums, BaseEntity)
```

Supporting infrastructure:

- `config/` — `SecurityConfig`, `PasswordConfig`, `OpenApiConfig`, `TimeZoneConfig`, `DataInitializer`
- `service/event/` — post-commit file persistence listener (Observer pattern)
- `util/` — `MoneyFormatter` (tr-TR currency), `MaskingUtils`, `PagingUtils`, `PageLinks`
- `src/main/resources/templates/` — Thymeleaf views (`auth`, `customer`, `admin`, fragments, error pages)
- `src/main/resources/static/` — custom CSS, jQuery helpers, vendored Bootstrap 5.3.8 / Bootstrap Icons 1.13.1 / jQuery 3.7.1 / Inter font

### Package structure

```
com.patika.atm
├── AtmBankingApplication.java
├── config/            SecurityConfig, PasswordConfig, OpenApiConfig, TimeZoneConfig, DataInitializer
├── domain/            BaseEntity, Admin, Customer, AccountTransaction, AuditEvent
│   └── enums/         Role, AccountStatus, TransactionType, TransactionStatus, AuditEventType
├── dto/               form requests + read models (CustomerSummary, TransactionView, AdminDashboard, ...)
├── exception/         BusinessException hierarchy + ErrorCode
├── repository/        AdminRepository, CustomerRepository, AccountTransactionRepository, AuditEventRepository
├── security/          AccountUserDetails, AccountUserDetailsService, success/failure handlers
├── service/           AuthService, BankingService, CustomerService, TransactionQueryService,
│                      AuditService, DashboardService, ViewMapper, FileStorageService, CsvFileStorageService
│   ├── command/       RegisterCommand, TransactionCommand
│   ├── event/         CustomerRegisteredEvent, TransactionCompletedEvent, FilePersistenceListener
│   ├── result/        TransactionResult, LoginOutcome
│   └── transaction/   TransactionStrategy, AbstractTransactionStrategy, Deposit/Withdraw/Transfer,
│                      TransactionStrategyFactory, ReferenceGenerator
├── util/              MoneyFormatter, MaskingUtils, PagingUtils, PageLinks
└── web/               AuthController, HomeController, CustomerController, AdminController, GlobalModelAttributes
    ├── api/           AdminApiController, ApiError
    └── exception/     GlobalExceptionHandler (MVC pages), ApiExceptionHandler (REST)
```

---

## 5. Design patterns

| Pattern | Implementation | Why |
|---|---|---|
| **Strategy** | `TransactionStrategy` + `DepositStrategy`, `WithdrawStrategy`, `TransferStrategy` | Each banking operation has its own validation/mutation rules |
| **Template Method** | `AbstractTransactionStrategy.execute()` is `final`: `validate()` → `apply()` | Guarantees validation runs before any balance mutation |
| **Factory** | `TransactionStrategyFactory` maps `TransactionType` → strategy via `EnumMap` + Stream collector | `BankingService` stays closed for modification when a new transaction type is added |
| **Facade** | `BankingService` hides strategy lookup, transaction boundary, audit and file event publishing | Controllers call one simple method per operation |
| **Adapter** | `AccountUserDetails.fromAdmin/fromCustomer` adapts domain entities to Spring Security `UserDetails` | Domain stays independent of the security framework |
| **Builder** | Lombok `@SuperBuilder` on entities, `@Builder` on `AuditEvent`; static factories on `TransactionCommand` | Readable object construction, immutable commands/results |
| **Observer** | Spring `ApplicationEventPublisher` → `FilePersistenceListener` (`@TransactionalEventListener(AFTER_COMMIT)`) | CSV file I/O runs only after the DB transaction commits |
| **Repository** | Spring Data JPA repositories | Persistence abstraction, derived queries + JPQL + paging |
| **DTO / Mapper** | `ViewMapper` converts entities to read models (`CustomerDetail`, `TransactionView`, …) | No entity leaks to views/API; masked password field |
| **Singleton** | All `@Service`/`@Component` beans are singleton-scoped by Spring | Stateless services |

Other design choices: pessimistic row locks (`PESSIMISTIC_WRITE`) and ordered locking for transfers
to prevent deadlocks, `@Version` optimistic lock on `Customer`, `@Transactional(noRollbackFor = BusinessException.class)`
on banking methods so failed-attempt audits survive while balances are never partially modified.

---

## 6. OOP, SOLID and clean code notes

- **Encapsulation**: entities expose behaviour (`Customer.isBlocked()`), enums carry labels and
  behaviour (`AccountStatus.isActive()`, `TransactionType.isTransfer()`, `AuditEventType.isFailure()`).
- **Single responsibility**: `AuthService` (registration/login rules), `BankingService` (money
  movement orchestration), `AuditService` (audit persistence + log), `FileStorageService` (CSV I/O),
  `DashboardService` (reporting), each strategy (one operation).
- **Open/closed**: a new operation = new `TransactionStrategy` bean; `TransactionStrategyFactory`
  discovers it automatically.
- **Liskov**: all strategies share the same `TransactionCommand` → `TransactionResult` contract.
- **Interface segregation**: `FileStorageService` only exposes file operations; `TransactionStrategy`
  only `type()` and `execute()`.
- **Dependency inversion**: controllers depend on services, services on repository interfaces;
  constructor injection everywhere; no field injection, no static service locators.
- **Optional** is used instead of `null` checks for lookups (`AccountUserDetailsService`,
  repositories, `TransactionStrategyFactory`).
- **Stream API** is used for aggregations and transformations in `DashboardService`,
  `CustomerService`, `TransactionStrategyFactory`, `PageLinks` and `CsvFileStorageService`.
- **Enums** are persisted as strings (`@Enumerated(EnumType.STRING)`) and used as map keys/filters.
- **Error handling**: `BusinessException` → `InsufficientFundsException`, `ResourceNotFoundException`,
  `DuplicateResourceException`; MVC controllers show Turkish flash messages; REST advice returns JSON
  errors; MVC advice renders `error/403`, `error/404`, `error/500`.
- **Validation**: Jakarta Validation on form DTOs (`@NotBlank`, `@Email`, `@Pattern`, `@DecimalMin`,
  `@Digits`) plus service-level guards (`amount ≥ 0.01`, scale ≤ 2, max amount, same-account transfer,
  blocked target, insufficient funds).
- **Concurrency**: deposit/withdraw lock one customer row; transfer locks both rows in ascending ID
  order; all mutations are inside `@Transactional`.

---

## 7. Database and EER

![EER diagram](docs/eer-diagram.png)

- `admins` 1 — N `customers` via `customers.admin_id` (`Admin.customers` `@OneToMany`,
  `Customer.admin` `@ManyToOne`, lazy fetch, non-null FK).
- `customers` 1 — N `account_transactions` as `source_customer_id`; 0..1 — N as
  `target_customer_id` (nullable, only for transfers).
- `customers` 0..1 — N `audit_events` via nullable `customer_id` (admin events have no customer).
- Unique constraints: `admins.username`, `admins.email`, `customers.username`, `customers.email`,
  `account_transactions.reference_no`.
- Indexes: `customers(admin_id)`, `customers(username)`, `account_transactions(source_customer_id)`,
  `account_transactions(target_customer_id)`, `account_transactions(created_at)`,
  `audit_events(type, created_at)`, `audit_events(customer_id)`.
- Money columns are `DECIMAL(19,2)` (`BigDecimal`), never floating point.
- A transfer is a **single** transaction row with source, target, source balance after, target
  balance after; the same row appears as OUT for the sender and IN for the receiver.
- Seed data (only when the database is empty) creates the demo accounts, 8 transactions, and login
  history, including one transaction today so the admin dashboard is meaningful.

---

## 8. Security

- **Spring Security 6** form login on `/login`, logout on `POST /logout`, CSRF enabled for all
  forms, session fixation protection, `JSESSIONID` invalidation on logout.
- **BCrypt** password hashing (`PasswordConfig`); password hashes are never returned by DTOs or
  written to CSV/logs. UI/API show `••••••••` and the profile page explains that the password is
  BCrypt-hashed.
- **Roles**: `/customer/**` requires `ROLE_CUSTOMER`; `/admin/**` and `/api/**` require
  `ROLE_ADMIN`; other pages require authentication. Login page, register page, static assets,
  Swagger UI and H2 console are public (H2 console is development-only).
- **3-attempt rule**: wrong password → `LoginFailureHandler` calls `AuthService.recordFailedLogin`;
  counter and `status` are updated atomically; the third failure sets `BLOCKED`; subsequent logins
  show the blocked message. `AccountUserDetails.isAccountNonLocked()` enforces the block at
  authentication time. Admin can unlock from the customer detail page (audited as
  `ACCOUNT_UNLOCKED`). Admin accounts are not locked by this customer rule.
- **API security**: unauthenticated `/api/**` returns `401`; non-admin returns `403`.
  Swagger UI is public for documentation, but `Try it out` calls require an authenticated admin
  session in the same browser.
- **Headers**: `X-Frame-Options: SAMEORIGIN` for the H2 console, CSRF ignored only for
  `/h2-console/**`.

---

## 9. Logging, audit and file I/O

- `logs/atm.log` — application log, rolling by day/size (Logback, `logback-spring.xml`).
- `logs/audit.log` — dedicated `AUDIT` logger: one structured line per business event with type,
  actor, customer id, amount, reference, IP, message.
- `audit_events` table — the same events persisted for the admin UI:
  `REGISTER`, `LOGIN_SUCCESS`, `LOGIN_FAILED`, `LOGIN_BLOCKED`, `ADMIN_LOGIN`,
  `DEPOSIT_SUCCESS/FAILED`, `WITHDRAW_SUCCESS/FAILED`, `TRANSFER_SUCCESS/FAILED`,
  `ACCOUNT_UNLOCKED`, `EXPORT`.
- **Sensitive data masking**: emails in audit messages are masked (`a***@domain`), passwords are
  never logged, IPs are stored for login/transaction traceability.
- **CSV files** (UTF-8):
  - `data/customers.csv` — appended on registration (after commit); fields:
    `created_at,id,username,full_name,email,status,balance` — no password column.
  - `data/transactions.csv` — appended for every successful deposit/withdraw/transfer (after commit);
    fields: `created_at,reference_no,type,status,amount,source_username,target_username,source_balance_after,target_balance_after,description`.
  - Admin export endpoints stream the current database state with a UTF-8 BOM for Excel:
    `GET /admin/export/customers.csv`, `GET /admin/export/transactions.csv` (audited as `EXPORT`).
  - `FileStorageService.readCustomerRecords()` / `readTransactionRecords()` provide the file input
    side and are covered by tests.
- The demo seed also writes its 3 customers and 8 transactions to `data/customers.csv` and
  `data/transactions.csv`, so both I/O files are populated on the first run.
- File writes are best-effort after commit: an I/O error is logged and never rolls back a banking
  transaction.

---

## 10. Paging

| Page | Endpoint | Notes |
|---|---|---|
| Customer transaction history | `GET /customer/transactions` | filter by `type`, sizes 5/10/20/50 |
| Admin customers | `GET /admin/customers` | search by name/username/e-mail, sizes 5/10/20/50 |
| Admin today's logins | `GET /admin/logins` | sizes 5/10/20/50 |
| Admin audit trail | `GET /admin/audits` | filter by event type, sizes 5/10/20/50 |

`PagingUtils` clamps page/size to safe values; `PageLinks` builds links and a 5-number window using
the Stream API. Spring Data `Page` is wrapped in `PageResponse<T>` for the REST API.

---

## 11. REST API and Swagger UI

- Swagger UI: <http://localhost:8080/swagger-ui.html> (redirects to `/swagger-ui/index.html`)
- OpenAPI JSON: <http://localhost:8080/v3/api-docs>
- All endpoints are **read-only** and require an authenticated ADMIN session.

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/v1/admin/dashboard` | customer count, total balance, today's logins, today's volume, 7-day series, top customers, recent transactions |
| GET | `/api/v1/admin/customers?page=0&size=10&query=` | paged/searchable customer summaries |
| GET | `/api/v1/admin/customers/{id}` | customer detail (masked password) |
| GET | `/api/v1/admin/customers/{id}/transactions?page=0&size=10` | paged transaction views for one customer |
| GET | `/api/v1/admin/logins/today?page=0&size=10` | today's customer logins (INNER JOIN) |
| GET | `/api/v1/admin/audits?type=&page=0&size=10` | paged audit trail with optional type filter |

Example:

```bash
# after logging in as admin in the browser, reuse the session cookie
curl -b cookies.txt http://localhost:8080/api/v1/admin/dashboard
```

---

## 12. Diagrams

PlantUML sources and rendered PNGs:

| Diagram | PNG | Source |
|---|---|---|
| Domain model & repositories class diagram | [`uml-class-diagram.png`](docs/uml-class-diagram.png) | [`uml-class-diagram.puml`](docs/uml-class-diagram.puml) |
| Service layer & patterns class diagram | [`uml-service-diagram.png`](docs/uml-service-diagram.png) | [`uml-service-diagram.puml`](docs/uml-service-diagram.puml) |
| Layered architecture | [`uml-layer-architecture.png`](docs/uml-layer-architecture.png) | [`uml-layer-architecture.puml`](docs/uml-layer-architecture.puml) |
| Transfer sequence diagram | [`uml-sequence-transfer.png`](docs/uml-sequence-transfer.png) | [`uml-sequence-transfer.puml`](docs/uml-sequence-transfer.puml) |
| Database EER diagram | [`eer-diagram.png`](docs/eer-diagram.png) | [`eer-diagram.puml`](docs/eer-diagram.puml) |

Re-render (requires PlantUML and Graphviz, or use the IntelliJ PlantUML plugin):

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
| `BankingServiceIntegrationTest` | deposit increases balance and writes transaction + audit + CSV; insufficient withdrawal is rejected and audited; transfer moves both balances and appears IN/OUT in histories; self/unknown transfers fail; registration hashes password (BCrypt) and writes DB + CSV without secrets; 3 failed logins block; admin unlock restores; successful login resets attempts and stores last login |
| `AdminReportingIntegrationTest` | 12-customer paging/search; today's logins exclude admin/yesterday events and use customer join; audit paging/filter; dashboard aggregates with Stream API; CSV exports have headers, Turkish characters, and no passwords |
| `WebSecurityIntegrationTest` | public login/register pages; customer login redirect + customer page access + admin/API 403; admin login + dashboard/API/customers/audits; 3 wrong passwords → `/login?locked=1`; anonymous API → 401 |

Test profile (`src/test/resources/application-test.yml`) uses H2 in-memory, `create-drop`, seed
disabled, and writes CSV/logs under `target/`.

---

## 14. Notes and limitations

- This is a single-bank demo: the first admin owns all customers; multi-bank / branch support is out
  of scope.
- Login lock applies to customer accounts (the requirement is about customers); admin accounts log
  failures but are not auto-blocked to avoid locking the only administrator.
- Transfers are identified by recipient **username** (no IBAN/account number), matching the project
  scope.
- H2 console and demo credentials are for local/course use only; change them or disable seeding
  (`app.seed.enabled=false`) for a real deployment.
- The service layer returns DTO read models; entities are mapped inside transactions with
  `ViewMapper` to avoid lazy-loading leaks (`spring.jpa.open-in-view=false`).
- CSV files are append-only snapshots for the I/O requirement; the database remains the source of
  truth.

---

## 15. License

MIT — see [LICENSE](../LICENSE).
