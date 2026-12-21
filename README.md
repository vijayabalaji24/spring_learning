# Credit Card Service — Spring Boot Learning Project

A from-scratch Spring Boot backend for a credit card management system, built to prepare for
Spring Boot backend developer interviews. It's intentionally scoped like a real (small) production
service: layered architecture, validation, centralized error handling, DTOs separate from
entities, pagination, and both unit and integration tests.

## Domain model

```
Customer (1) ---- (many) CreditCard (1) ---- (many) Transaction
```

- **Customer** — name, email (unique), phone, address.
- **CreditCard** — belongs to a customer. Has a `creditLimit`, a live `availableBalance`, a
  `status` (ACTIVE / BLOCKED / EXPIRED / CANCELLED), and a masked card number in API responses.
- **Transaction** — belongs to a card. `PURCHASE` reduces available balance (rejected if it would
  go negative), `PAYMENT` and `REFUND` restore it, capped at the credit limit.

This gives us real business rules to reason about instead of plain CRUD — the same shape of logic
interviewers probe for (state machines, invariants, "what happens when two things happen at once").

## Project layout

```
src/main/java/com/creditcard/app/
  entity/         JPA entities + enums (CardType, CardStatus, TransactionType, TransactionStatus)
  repository/     Spring Data JPA interfaces
  dto/            Request/response DTOs (never expose entities directly over the API)
  mapper/         Hand-written entity <-> DTO mappers
  service/        Interfaces + impl/ — business logic, transaction boundaries
  orchestration/  Sits between controllers and services — see "Orchestration layer" below
  controller/     REST endpoints (call orchestration, never services, directly)
  exception/      Custom exceptions + GlobalExceptionHandler (@RestControllerAdvice)
  config/         OpenAPI (Swagger) config, DataSeeder (dev seed data)
  security/       Spring Security + JWT — see "Security" below
    entity/       AppUser (login identity), Role
    repository/   AppUserRepository
    auth/         AppUserPrincipal (UserDetails), CustomUserDetailsService
    jwt/          JwtService (issue/parse tokens), JwtAuthenticationFilter
    config/       SecurityConfig (filter chain), RestAuthEntryPoints (JSON 401/403 bodies)
    controller/   AuthController (/api/auth/login)
    SecurityService / SecurityServiceImpl  — the contract orchestration calls for authZ
src/test/java/com/creditcard/app/
  service/      Unit tests (Mockito) for business logic
  *IntegrationTest.java   Full-stack test (@SpringBootTest + MockMvc) against real H2
```

## Orchestration layer

`CustomerController` / `CardController` / `TransactionController` never call
`CustomerService` / `CardService` / `TransactionService` directly. Each controller calls a
matching class in `orchestration/` — `CustomerOrchestrationService`, `CardOrchestrationService`,
`TransactionOrchestrationService` — which is the single place a request passes through between
"this is an HTTP call" and "this is business logic":

```
Controller -> OrchestrationService -> SecurityService (authorize)
                                    -> *Service (business logic) -> Repository
```

Every orchestration method's first line is an authorization check against `SecurityService`
(ADMIN-only, or "the caller must own this customerId"), and only then does it delegate to the
business-logic service — the same call the controller used to make directly. This keeps two
concerns cleanly separated: `*ServiceImpl` still owns business rules and transaction boundaries
(README section below is all still accurate), while orchestration owns "is this caller allowed to
reach that logic at all". A transaction has no `customerId` of its own, so
`TransactionOrchestrationService` resolves ownership by looking up the transaction's card first
(`cardId -> CardResponse.customerId`) before asking `SecurityService` for a decision.

Access rules as implemented:

| Operation | Who |
|---|---|
| Create/view/update a customer, issue/view/update-limit a card | ADMIN, or the customer who owns it |
| List all customers, list all cards, list all transactions | ADMIN only |
| Block/activate/delete a card, delete a customer | ADMIN only |
| Create/view/update/delete a transaction | ADMIN, or the owner of the transaction's card |

## Security

Every `/api/**` endpoint (except `/api/auth/**`) requires a JWT bearer token. Login identities
(`AppUser`: username/password/role/customerId) are separate from the domain's `Customer` entity —
an `AppUser` with `role: CUSTOMER` is linked to one `Customer` via `customerId`; an `AppUser` with
`role: ADMIN` has `customerId: null` and bypasses ownership checks entirely.

```bash
# Log in — DataSeeder seeds admin/admin123 (ADMIN) and vijay/vijay123 (CUSTOMER, owns customer id 1)
curl -s -X POST localhost:8080/api/auth/login -H 'Content-Type: application/json' -d '{
  "username": "admin", "password": "admin123"
}'
# => {"token": "eyJ...", "username": "admin", "role": "ADMIN"}

# Use the token on every subsequent call
curl -s localhost:8080/api/customers -H 'Authorization: Bearer eyJ...'
```

`JwtAuthenticationFilter` runs once per request ahead of the dispatcher, validates the bearer
token, and populates `SecurityContextHolder` with an `AppUserPrincipal` (role + linked
`customerId`) — that's what `SecurityServiceImpl` reads when the orchestration layer asks it to
authorize a request. Requests rejected inside the filter chain (missing/invalid token, or
authenticated-but-not-authorized) never reach a controller, so they can't be caught by
`@RestControllerAdvice`; `RestAuthEntryPoints` gives those the same `ApiError` JSON shape as every
other error response instead of Spring Security's default empty 401/403 body.

## Running it

```bash
./mvnw spring-boot:run
```

The app starts on `http://localhost:8080` with the H2 in-memory database, pre-seeded with one
customer and one card (see `DataSeeder`).

- **Swagger UI** (interactive API docs): http://localhost:8080/swagger-ui.html
- **H2 console** (inspect the actual tables/rows): http://localhost:8080/h2-console
  - JDBC URL: `jdbc:h2:mem:creditcarddb`, user `sa`, empty password
- **Actuator health check**: http://localhost:8080/actuator/health

Run the tests:

```bash
./mvnw test
```

## API quick reference

Every resource has full CRUD: Create, Read (single + list), Update, Delete.

| Method | Path                              | Purpose                          |
|--------|------------------------------------|-----------------------------------|
| POST   | `/api/customers`                  | Create a customer                 |
| GET    | `/api/customers/{id}`             | Get a customer                    |
| GET    | `/api/customers`                  | List customers                    |
| PUT    | `/api/customers/{id}`             | Update a customer                 |
| DELETE | `/api/customers/{id}`             | Delete a customer (cascades to their cards + transactions) |
| POST   | `/api/cards`                      | Issue a card to a customer        |
| GET    | `/api/cards/{id}`                 | Get a card                        |
| GET    | `/api/cards`                      | List all cards (paginated)        |
| GET    | `/api/cards/customer/{customerId}`| List a customer's cards           |
| PUT    | `/api/cards/{id}`                 | Update credit limit                |
| PATCH  | `/api/cards/{id}/block`           | Block a card                      |
| PATCH  | `/api/cards/{id}/activate`        | Reactivate a card                 |
| DELETE | `/api/cards/{id}`                 | Delete a card (cascades to its transactions) |
| POST   | `/api/transactions`               | Create a transaction (PURCHASE/PAYMENT/REFUND) |
| GET    | `/api/transactions/{id}`          | Get a transaction                 |
| GET    | `/api/transactions`               | List all transactions (paginated) |
| GET    | `/api/transactions/card/{cardId}` | Paginated transaction history for one card |
| PUT    | `/api/transactions/{id}`          | Update transaction metadata (merchant/category only — see below) |
| DELETE | `/api/transactions/{id}`          | Delete a transaction (reverses its effect on the card balance) |

### Example flow (curl)

Every endpoint below `/api/` needs a bearer token — see "Security" above for how to get one.

```bash
TOKEN=$(curl -s -X POST localhost:8080/api/auth/login -H 'Content-Type: application/json' -d '{
  "username": "admin", "password": "admin123"
}' | python3 -c "import sys,json; print(json.load(sys.stdin)['token'])")

# 1. Create a customer
curl -s -X POST localhost:8080/api/customers -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' -d '{
  "fullName": "Jane Doe", "email": "jane@example.com", "phoneNumber": "9999999999"
}'

# 2. Issue a card (use the id returned above as customerId)
curl -s -X POST localhost:8080/api/cards -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' -d '{
  "customerId": 2, "cardType": "VISA", "creditLimit": 5000
}'

# 3. Make a purchase (use the card id returned above)
curl -s -X POST localhost:8080/api/transactions -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' -d '{
  "cardId": 2, "amount": 1200, "merchantName": "Amazon", "category": "SHOPPING", "transactionType": "PURCHASE"
}'

# 4. Try to overspend — expect HTTP 422
curl -s -X POST localhost:8080/api/transactions -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' -d '{
  "cardId": 2, "amount": 999999, "merchantName": "Big TV", "transactionType": "PURCHASE"
}'
```

## Concepts this project demonstrates (interview cheat-sheet)

**Layered architecture** — Controller (HTTP concerns only) → Service (business logic + transaction
boundary) → Repository (persistence). Interviewers ask "why not put logic in the controller?" —
because it couples business rules to HTTP, makes them untestable without a servlet context, and
prevents reuse (e.g., a batch job calling the same logic).

**DTOs vs entities** — controllers never accept or return JPA entities directly. Why: entities
carry lazy associations that blow up on serialization (`LazyInitializationException`), and
exposing them leaks persistence details (and in this domain, the raw card number) straight into
the API contract. `CardMapper` masks the PAN before it ever reaches a response.

**`@Transactional` and dirty checking** — `TransactionServiceImpl.createTransaction` loads the
`CreditCard`, mutates `availableBalance` with a plain setter, and never calls `save()`. Because the
entity is *managed* (loaded inside an open transaction), Hibernate detects the change and flushes
it on commit automatically. This is "dirty checking" — a very common interview question ("does
JPA save entity changes automatically? when?").

**Why the balance update and the transaction insert are one method** — both happen inside a single
`@Transactional` boundary, so if the insert fails, the balance change rolls back too. This is the
classic "keep invariants inside one transaction" pattern — ask yourself what would happen here if
save() failed after the balance was already changed in a separate transaction.

**`readOnly = true`** — read methods are marked separately; it lets Hibernate skip dirty-checking
overhead for that transaction. Small optimization, frequently asked as a "what does this actually
do" question.

**Lombok pitfalls** — entities use `@Getter/@Setter` + a scoped `@ToString`, *not* `@Data`.
`@Data` generates `equals`/`hashCode`/`toString` across all fields, and with a bidirectional
`Customer <-> CreditCard` relationship that recurses infinitely. Knowing this is a common
"gotcha" question for anyone who's used Lombok casually.

**Validation** — `@Valid` + Bean Validation annotations (`@NotBlank`, `@Email`, `@DecimalMin`) on
request DTOs. Validation failures are caught centrally by `GlobalExceptionHandler` and turned into
a structured 400 response with a `fieldErrors` map, not a raw stack trace.

**Centralized exception handling** — `@RestControllerAdvice` + `@ExceptionHandler` per exception
type maps domain exceptions to the right HTTP status: `ResourceNotFoundException` → 404,
`DuplicateResourceException` → 409, `InsufficientCreditLimitException` → 422,
`CardNotActiveException` → 400. This keeps controllers free of try/catch and keeps the
"exception → status code" decision in one place.

**Open Session In View disabled** (`spring.jpa.open-in-view: false`) — Boot enables OSIV by
default, which keeps a DB connection open for the entire request so lazy fields can still be
touched from anywhere (e.g. during JSON serialization). That's convenient but hides N+1 query bugs
and holds connections longer than necessary. Here, all lazy access happens deliberately inside
`@Transactional` service methods before the DTO is built — a more explicit, more testable pattern.
Interviewers who ask "what's OSIV and why would you turn it off" are checking for this.

**Update/delete that preserve invariants, not just rows** — `PUT /api/cards/{id}` can raise or
lower a credit limit, but rejects lowering it below what's currently utilized (you can't set a
1000 limit to 300 if 400 is already spent — `CardServiceImpl.updateCreditLimit`). `DELETE
/api/transactions/{id}` doesn't just remove the row: it reverses the transaction's effect on the
card's `availableBalance` first (`TransactionServiceImpl.reverseBalanceChange`), so the balance
never drifts out of sync with history. This is the kind of "what else has to change" thinking
interviewers are checking for when they ask you to add delete to a stateful resource — a naive
delete would silently corrupt the balance.

**Separate update DTOs from create DTOs** — `CardUpdateRequest` only exposes `creditLimit`
(not `customerId`/`cardType`, which shouldn't change after issuance), and
`TransactionUpdateRequest` only exposes `merchantName`/`category` (not `amount`/`transactionType` —
editing those after the fact would desync the balance from the audit trail, so the "correction"
path is a new offsetting transaction, not a mutation). Reusing one DTO for both create and update
is a common shortcut that quietly makes every field "sometimes required, sometimes not."

**Pagination** — `GET /api/transactions/card/{cardId}` takes a `Pageable` (`?page=0&size=10&sort=transactionDate,desc`)
and returns a `Page<TransactionResponse>`, not a raw list — realistic for any endpoint that can grow
unbounded (a card can accumulate thousands of transactions).

**Interfaces for services** — `CustomerService`/`CardService`/`TransactionService` are interfaces
implemented by `*ServiceImpl`. In a single-implementation app this looks unnecessary, but it's the
standard answer to "why program to an interface": easier mocking in controller-layer tests, and a
seam for swapping implementations (e.g., a caching decorator) without touching callers.

**Testing pyramid** — `TransactionServiceImplTest` is a pure unit test: repositories are mocked
with Mockito, no Spring context loads, runs in milliseconds. `CreditCardFlowIntegrationTest` boots
the *whole* application (`@SpringBootTest`) and drives real HTTP-shaped requests through
`MockMvc` against the real H2 database — this is what actually proves the layers wire together
correctly. Knowing when to reach for which is a very common interview topic.

## What's deliberately left out (next phases)

- **PostgreSQL + Docker Compose** — H2 is great for fast iteration but resets on every restart;
  swapping in Postgres via `docker-compose.yml` is a realistic follow-up and a common "how would
  you productionize this" interview question.
- **Testcontainers** — once on Postgres, integration tests can spin up a real Postgres container
  instead of relying on H2's SQL-compatibility mode.
- **Optimistic locking** (`@Version` on `CreditCard`) — right now two concurrent purchases on the
  same card could both read the same `availableBalance` before either writes back (a classic
  lost-update race condition). Worth deliberately reproducing and then fixing with `@Version` as
  a dedicated exercise.
- **Caching** (`@Cacheable` on card lookups), **scheduled jobs** (auto-expire cards past
  `expiryDate`), and **Kafka/events** (publish a `TransactionCreated` event) are all natural
  "what would you add next" extensions for a fintech-style backend.
