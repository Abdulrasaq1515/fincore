# FinCore — Payment Infrastructure API

A CBN-aware payment infrastructure platform built with Spring Boot, covering the full transaction lifecycle: wallet creation, internal transfers, PSP deposits, payouts, fraud detection, KYC enforcement, and an append-only audit log.

## Stack

| Layer | Technology |
|---|---|
| Runtime | Java 21, Spring Boot 3.3 |
| Database | PostgreSQL 16 (double-entry ledger, row-level locks) |
| Cache / Rate limiting | Redis 7 |
| Messaging | RabbitMQ 3.13 |
| Circuit breakers | Resilience4j 2.2 |
| Auth | JWT (jjwt 0.12) + BCrypt |
| Migrations | Flyway |
| Container | Docker + Docker Compose |

---

## Architecture decisions

**Concurrent transfers / deadlock prevention**
Parallel transfers on the same wallet can overspend or deadlock under `SELECT FOR UPDATE`. Wallet locks are always acquired in a fixed UUID-sorted order, so two concurrent transfers can never form a wait cycle. Trade-off: writes on a busy wallet are serialized, accepting lower throughput for guaranteed balance correctness.

**Idempotency**
A client retrying after a timeout could move money twice. Every write endpoint requires an `idempotency-key`. A replayed request returns the original result instead of repeating the operation. Keys are stored with a unique DB constraint — the database enforces this, not application logic.

**Double-entry ledger**
A single mutable balance column can't be audited. Every transfer creates paired debit + credit ledger entries. Any balance can be rebuilt from its entries. Cost: two extra writes per transfer and slightly more complex queries.

**PSP failover**
A payment provider outage should not stop payouts. Paystack and Flutterwave sit behind Resilience4j circuit breakers. If the primary PSP circuit is open, the request falls over to the next provider. A nightly reconciliation job (01:00 AM cron) flags any `PENDING` payment transactions older than 1 hour for manual review against PSP settlement reports.

**Fraud detection (3 layers)**
1. Pre-transaction rules — synchronous, blocks the request (amount limit rule)
2. In-transaction velocity — Redis counter per wallet per hour (20 tx/hr limit)
3. Async graph analysis — published to RabbitMQ post-transfer, consumed by `FraudGraphConsumer` for pattern matching

**CBN compliance**
- KYC tier enforcement (Tier 1/2/3) with single and daily transfer limits enforced via Redis
- AML velocity checks in the fraud engine
- Append-only audit log (`@Immutable` JPA entity) on all mutations

---

## API Reference

All endpoints except `/api/v1/auth/**` and `/actuator/health` require a Bearer JWT.

### Auth
```
POST /api/v1/auth/register    { "email": "...", "password": "..." }
POST /api/v1/auth/login       { "email": "...", "password": "..." }  → { "token": "..." }
```

### Wallet
```
POST /api/v1/wallets?currency=NGN          Create wallet (one per user)
GET  /api/v1/wallets/me                    Get my wallet + balance
GET  /api/v1/wallets/me/ledger             Full double-entry ledger history
POST /api/v1/wallets/me/freeze             [ADMIN] Freeze wallet
POST /api/v1/wallets/me/activate           [ADMIN] Activate wallet
```

### Transfers (internal)
```
POST /api/v1/transfers                     Execute transfer
  { "idempotencyKey": "...", "debitWalletId": "...", "creditWalletId": "...",
    "amount": 5000, "currency": "NGN", "reference": "..." }

GET  /api/v1/transfers                     My transfer history
POST /api/v1/transfers/{id}/reverse        Reverse a completed transfer
```

### Payments (PSP)
```
POST /api/v1/payments/deposit              Fund wallet via PSP
  { "idempotencyKey": "...", "amount": 10000, "currency": "NGN" }

POST /api/v1/payments/payout               Withdraw to bank account
  { "idempotencyKey": "...", "amount": 5000, "currency": "NGN",
    "accountNumber": "0123456789", "bankCode": "058" }

GET  /api/v1/payments/history              My payment history
```

### KYC
```
GET  /api/v1/kyc/me                        My current KYC tier
POST /api/v1/kyc/{userId}/upgrade?tier=TIER_2   [ADMIN] Upgrade user tier
```

### CBN KYC Tier Limits
| Tier | Single Transfer | Daily Limit |
|---|---|---|
| TIER_1 | ₦50,000 | ₦300,000 |
| TIER_2 | ₦200,000 | ₦500,000 |
| TIER_3 | ₦5,000,000 | ₦10,000,000 |

---

## Running locally

### Prerequisites
- Docker + Docker Compose
- Java 21 (for running without Docker)

### Full stack via Docker
```bash
cp .env.example .env
# Edit .env — set a real JWT_SECRET (min 32 chars)

docker compose up --build
```

App starts at `http://localhost:8080` after Postgres, Redis, and RabbitMQ pass healthchecks.

### Local dev (infra in Docker, app on host)
```bash
docker compose up postgres redis rabbitmq

./mvnw spring-boot:run
```

### Environment variables
Copy `.env.example` to `.env` and fill in:

| Variable | Description |
|---|---|
| `POSTGRES_DB` | Database name |
| `POSTGRES_USER` | DB username |
| `POSTGRES_PASSWORD` | DB password |
| `REDIS_HOST` | Redis hostname |
| `RABBITMQ_USER` | RabbitMQ username |
| `RABBITMQ_PASS` | RabbitMQ password |
| `JWT_SECRET` | **Min 32-char secret. Never commit this.** |
| `JWT_EXPIRATION_MS` | Token TTL in ms (default 3600000 = 1hr) |

---

## Deploying to Render

Render does not support `docker-compose` multi-service deployments directly. Each service is provisioned separately. The `render.yaml` in this repo defines them all as infrastructure-as-code.

### One-time setup

1. Push this repo to GitHub
2. Go to [render.com](https://render.com) → New → Blueprint
3. Connect your GitHub repo — Render reads `render.yaml` automatically
4. Set the secret environment variables in the Render dashboard (anything marked `sync: false` in `render.yaml`):
   - `JWT_SECRET` — generate with `openssl rand -base64 32`
5. Click **Apply** — Render provisions Postgres, Redis, and the web service

### Manual setup (without render.yaml)

1. **Postgres** → New → PostgreSQL → note the internal connection string
2. **Redis** → New → Redis → note the internal Redis URL
3. **RabbitMQ** → Render doesn't offer managed RabbitMQ. Use [CloudAMQP](https://www.cloudamqp.com) free tier
4. **Web Service** → New → Web Service → connect repo
   - Environment: Docker
   - Set all env vars from `.env.example` using the connection strings from steps 1-3

### Health check
Render uses `/actuator/health` as the health check endpoint — already configured and public.

---

## Project structure

```
src/main/java/com/fincore/
├── common/          ApiResponse, Money, GlobalExceptionHandler
├── config/          SecurityConfig, RabbitConfig, AsyncConfig
├── security/        JwtUtil, JwtAuthFilter, AuthService, AuthController
├── wallet/          Wallet entity, WalletService, WalletController
├── ledger/          LedgerEntry, LedgerService (double-entry)
├── transfer/        Transaction, TransferService, TransferController
├── payment/         PSP clients, PaymentService, PaymentController
├── fraud/           FraudEngine, rules/, FraudGraphConsumer
├── compliance/      KycService, KycProfile, AuditService, AuditLog
└── reconciliation/  ReconciliationJob (nightly cron)

src/main/resources/
├── application.yml
└── db/migration/    V1__init.sql → V4__payment_transactions.sql
```
