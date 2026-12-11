# banking-sim

A banking microservices simulation with two payment methods: **Pix** (Brazil's instant payment
system, run by the Central Bank) and **credit cards**.
Stack: **Spring Boot 4.2**, **Java 25** and **Maven 3.10.2** (via Maven Wrapper). Each service has
its own in-memory **H2** database, with schema migrations managed by **Flyway**.

## Architecture

```
                   ┌──────────────────┐
  Pix   :8082 ───► │                  │
                   │ account-service  │  balance and statement
  Card  :8083 ───► │      :8081       │  (idempotent debits/credits)
                   └──────────────────┘
```

| Service           | Port | Responsibility                                                         |
|-------------------|------|------------------------------------------------------------------------|
| `account-service` | 8081 | Checking accounts, balance and statement. The source of truth for money. |
| `pix-service`     | 8082 | Pix keys (DICT, the Pix key directory), transfers and charges (Pix as a payment method). |
| `card-service`    | 8083 | Card issuing, purchase authorization, installments and invoices.      |

Each service owns its database (*database per service*) and talks to the others only over HTTP,
through a declarative client (`@HttpExchange`).

### Design decisions

- **Idempotency.** Debits and credits in `account-service` carry a `referenceId`. Repeating the call
  returns the original entry without moving the balance again, so the other services can retry
  safely.
- **Saga for Pix transfers.** A transfer is recorded as `PENDING`; then the payer is debited and the
  payee is credited. If the credit fails, the payer is refunded (compensation). There is no database
  transaction spanning HTTP calls.
- **Idempotency-Key.** Repeating a transfer or payment `POST` with the same `Idempotency-Key` header
  does not create a second transfer. A transfer left `PENDING` (e.g. the account service was down)
  is resumed when the request is repeated.
- **Concurrency.** Pessimistic locking when moving balances and credit limits, and optimistic
  locking (`@Version`) on charges and invoices. Requests run on virtual threads.
- **Errors** follow the Problem Details format (RFC 9457), with a stable `code` field (e.g.
  `INSUFFICIENT_FUNDS`):
  - 400: validation;
  - 404: resource not found;
  - 409: conflict;
  - 422: business rule;
  - 503: downstream service unavailable.
- **Outcome in the body.** Transfers and purchases rejected by a business rule are recorded and
  return `201` with `status` `FAILED` or `DECLINED`. This happens, for example, with a transfer
  without enough balance or a purchase above the credit limit.
- **Card.** Only the last 4 digits are stored; the full number is shown only at issuance. A purchase
  reserves its full amount against the credit limit, and each paid invoice releases its share back.
- **Invoice.** Closes 7 days before the due date, either through a daily job or through the `/close`
  endpoint, which exists for simulation. Purchases made from the closing date on go to the next
  invoice.

## Running

Requirement: JDK 25 or later. Maven does not need to be installed.

```bash
./mvnw verify                                   # builds and runs all tests
./mvnw -pl account-service spring-boot:run      # in one terminal
./mvnw -pl pix-service spring-boot:run          # in another
./mvnw -pl card-service spring-boot:run         # in another
```

Add `-Dspring-boot.run.profiles=dev` for SQL logging and all Actuator endpoints.

In each service (change the port):

- Swagger UI: http://localhost:8081/swagger-ui.html
- H2 console: http://localhost:8081/h2-console (JDBC URL: `jdbc:h2:mem:accountdb`, `pixdb` or `carddb`; user `sa`)
- Health: http://localhost:8081/actuator/health

## Manual test script

```bash
# 1. Accounts (holderDocument is an 11-digit Brazilian CPF)
curl -s localhost:8081/api/accounts -H 'Content-Type: application/json' \
  -d '{"holderName":"Ana Souza","holderDocument":"11122233344","initialDeposit":500.00}'
curl -s localhost:8081/api/accounts -H 'Content-Type: application/json' \
  -d '{"holderName":"Corner Store","holderDocument":"55566677788"}'

# 2. The store's Pix key (types: CPF, EMAIL, PHONE, RANDOM)
curl -s localhost:8082/api/pix/keys -H 'Content-Type: application/json' \
  -d '{"accountId":"<STORE_ID>","type":"EMAIL","value":"contact@cornerstore.com"}'

# 3. Pix transfer
curl -s localhost:8082/api/pix/transfers -H 'Content-Type: application/json' -H 'Idempotency-Key: order-1' \
  -d '{"payerAccountId":"<ANA_ID>","payeeKey":"contact@cornerstore.com","amount":120.00}'

# 4. Pix charge (Pix as a payment method)
curl -s localhost:8082/api/pix/charges -H 'Content-Type: application/json' \
  -d '{"receiverKey":"contact@cornerstore.com","amount":59.90,"description":"Order 42"}'
curl -s localhost:8082/api/pix/charges/<TXID>/payments -H 'Content-Type: application/json' \
  -d '{"payerAccountId":"<ANA_ID>"}'

# 5. Card, installment purchase and invoice
curl -s localhost:8083/api/cards -H 'Content-Type: application/json' \
  -d '{"accountId":"<ANA_ID>","brand":"VISA","creditLimit":2000.00,"dueDay":10}'
curl -s localhost:8083/api/cards/<CARD_ID>/purchases -H 'Content-Type: application/json' \
  -d '{"merchant":"Electronics Store","amount":300.00,"installments":3}'
curl -s localhost:8083/api/cards/<CARD_ID>/invoices
curl -s -X POST localhost:8083/api/cards/<CARD_ID>/invoices/<INVOICE_ID>/close
curl -s -X POST localhost:8083/api/cards/<CARD_ID>/invoices/<INVOICE_ID>/payment

# 6. Statement
curl -s localhost:8081/api/accounts/<ANA_ID>/entries
```

## Endpoints

| Service  | Method and path                                        | Description                                 |
|----------|--------------------------------------------------------|---------------------------------------------|
| Accounts | `POST /api/accounts`                                   | Opens an account (optional initial deposit) |
|          | `GET /api/accounts/{id}`                               | Gets account and balance                    |
|          | `GET /api/accounts/{id}/entries`                       | Paginated statement                         |
|          | `POST /api/accounts/{id}/debits` and `/credits`        | Idempotent movement by `referenceId`        |
| Pix      | `POST /api/pix/keys`                                   | Registers a key (max. 5 per account)        |
|          | `GET/DELETE /api/pix/keys/{value}` · `GET ?accountId=` | Gets, deletes and lists keys                |
|          | `POST /api/pix/transfers`                              | Transfer (`Idempotency-Key` header)         |
|          | `GET /api/pix/transfers/{id}` · `GET ?accountId=`      | Gets and lists transfers                    |
|          | `POST /api/pix/charges` · `GET /api/pix/charges/{txid}`| Creates and gets a charge                   |
|          | `POST /api/pix/charges/{txid}/payments`                | Pays a charge                               |
| Card     | `POST /api/cards` · `GET /api/cards/{id}`              | Issues and gets a card                      |
|          | `POST /api/cards/{id}/block` and `/unblock`            | Blocks and unblocks                         |
|          | `POST/GET /api/cards/{id}/purchases`                   | Authorizes a purchase (up to 12 installments) and lists purchases |
|          | `GET /api/cards/{id}/invoices[/{invoiceId}]`           | Lists invoices and shows one with its items |
|          | `POST /api/cards/{id}/invoices/{invoiceId}/close`      | Closes the invoice early (simulation)       |
|          | `POST /api/cards/{id}/invoices/{invoiceId}/payment`    | Pays the invoice by debiting the account    |

## Project structure

```
banking-sim/
├── pom.xml                  # parent POM: versions, common dependencies, enforcer
├── account-service/         # com.bankingsim.account
├── pix-service/             # com.bankingsim.pix
│   ├── account/             # HTTP client for account-service + gateway (error translation)
│   ├── key/                 # Pix keys
│   ├── transfer/            # transfers (saga)
│   └── charge/              # charges
└── card-service/            # com.bankingsim.card
    ├── account/             # HTTP client for account-service
    ├── creditcard/          # card, billing cycle, Luhn-valid number
    ├── purchase/            # authorization and installments
    └── invoice/             # invoices, closing and payment
```

## Roadmap

- Concurrency tests: parallel debits on the same account and concurrent requests with the same
  `Idempotency-Key`.
- PostgreSQL with Testcontainers, plus a `docker-compose` to run the whole system.
- Load testing (throughput and p95/p99 latency) and JVM profiling with JFR.
- CI with GitHub Actions.
- Resilience on service-to-service calls (retry with backoff, circuit breaker) and distributed
  tracing.
- Authentication and authorization.
