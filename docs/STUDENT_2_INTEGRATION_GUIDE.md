# Student 1 ↔ Student 2 Integration Status & Contract Guide

This document records the **actual inspected integration state** between Student 1 (`application-service` `:8081`, `api-gateway` `:8080`) and Student 2 (`card-service` `:8083`, Credit Rating Service) as of branch inspection on `origin`.

---

## 1. Student 2 Service Availability (Inspected via `git fetch origin`)
- **`backend/card-service/`:** **PRESENT** on `origin/main` (merged from `origin/feature/virtual-card-security`, PR #3).
  - Spring Boot `3.3.6`, Java `17`, port `8083`, PostgreSQL `card_db`.
  - Implemented controllers:
    - `POST /api/v1/cards/{cardId}/activate` (requires `X-Customer-Id` header, body `{ "pin": "1234" }`)
    - `POST /api/v1/cards/{cardId}/pin` (requires `X-Customer-Id` header, body `{ "pin": "1234" }`)
  - Implemented entity fields (`VirtualCard`): `id` (`UUID`), `customerId` (`String`, max 64), `applicationId` (`String`, unique, max 64), `creditLimit` (`BigDecimal(15,2)`), `cardStatus` (`INACTIVE`, `ACTIVE`, `FROZEN`, `BLOCKED`, `CLOSED`).
  - **NOT yet implemented in `card-service`:** no `spring-kafka` dependency, no Kafka consumer for `application-submitted`, no Kafka producer for `card-decision-completed`, and no HTTP client calling `POST /internal/customers/verify`.
- **Credit Rating Service:** **NOT PRESENT** locally, on any remote branch, or in repository documentation.

---

## 2. Verified Compatibility
| Area | Student 1 | Student 2 (`origin/main:backend/card-service`) | Status |
| :--- | :--- | :--- | :--- |
| Port | Gateway routes to `8083` | `server.port: ${SERVER_PORT:8083}` | Compatible |
| Gateway route `/api/v1/cards/**` | Added `card-service-v1` route preserving path & `X-Customer-Id` | `/api/v1/cards/{cardId}/activate` & `/pin` | Compatible |
| Gateway route `/api/cards/**` | Preserved for frontend contract | Not yet implemented on `card-service` | **Mismatch / pending** |
| `applicationId` | `String` (`APP-<8-HEX>`, max 32) | `String` unique (max 64) | Compatible |
| `creditLimit` | `BigDecimal(15,2)` | `BigDecimal(15,2)` | Compatible |
| `customerId` | `Long` (PostgreSQL `IDENTITY`) | `String` (max 64) + `X-Customer-Id` header | Compatible if serialized as decimal string (`String.valueOf(customerId)`) |
| Kafka (`application-submitted`) | Produced as plain JSON (no `__TypeId__`) | Not implemented yet | **Blocker** |
| Kafka (`card-decision-completed`) | Consumed as plain JSON (no `__TypeId__`) | Not implemented yet | **Blocker** |
| `POST /internal/customers/verify` | Implemented on `:8081` (and via Gateway `:8080`) | Not called yet | **Blocker** |

---

## 3. Required Contracts for Student 2 to Implement

### 3.1 Consume `application-submitted`
- Topic: `application-submitted`
- Format: plain JSON (no `__TypeId__` header required)
- Suggested consumer group: `card-service-group` (or `credit-rating-group` if Credit Rating Service consumes it directly)
```json
{
  "applicationId": "APP-1001ABCD",
  "customerId": 101,
  "annualSalary": 250000,
  "existingCardCount": 0,
  "eventType": "APPLICATION_SUBMITTED"
}
```
> Process idempotently by `applicationId`. Convert numeric `customerId` to string (`String.valueOf(customerId)`) when storing in `virtual_cards.customer_id`.

### 3.2 Publish `card-decision-completed`
- Topic: `card-decision-completed`
- Format: plain JSON (no `__TypeId__` header required)
- Allowed `status` values: `APPROVED`, `DOCUMENTS_REQUIRED`, `REJECTED`, `FAILED`
```json
{
  "applicationId": "APP-1001ABCD",
  "status": "APPROVED",
  "creditScore": 500,
  "cardType": "PLATINUM",
  "creditLimit": 40000.00
}
```

### 3.3 Call Internal Identity Verification
- Endpoint: `POST http://localhost:8081/internal/customers/verify` (or via Gateway `http://localhost:8080/internal/customers/verify`)
```json
{
  "email": "gowtham@example.com",
  "identityDocumentType": "PASSPORT",
  "identityDocumentNumber": "DEMO12345"
}
```
Response (`200 OK`):
```json
{
  "verified": true,
  "customerId": 101,
  "message": "Customer identity verified successfully"
}
```
*(Omits `customerId` when `verified` is `false`; never returns `identityDocumentNumber`.)*

---

## 4. Remaining Blockers & Actions Needed from Student 2 (and Alignment with Student 3)
1. **Publish Credit Rating Service** (or confirm how credit score calculation communicates with `card-service`).
2. **Add `spring-kafka`** and Kafka broker config (`KAFKA_BOOTSTRAP_SERVERS`) to `backend/card-service/`.
3. **Consume `application-submitted`** and **publish `card-decision-completed`** matching the schemas above.
4. **Integrate `POST /internal/customers/verify`** in `card-service` before card activation/issuance if required by the flow.
5. **Confirm `customerId` format** (`Long` in Application Service → decimal `String` in `card-service` `X-Customer-Id` header and DB column).
6. **Align REST paths with Student 3 (`origin/main:frontend/src/services/api.js`):** Frontend currently calls `/api/cards/credentials` and `/api/cards/pin/change`, whereas `card-service` exposes `/api/v1/cards/{cardId}/activate` and `/api/v1/cards/{cardId}/pin`. Both `/api/cards/**` and `/api/v1/cards/**` are routed on the Gateway so neither is blocked once aligned.
7. **Security hygiene note for Student 2:** `origin/main:backend/card-service/src/main/resources/application.yml` currently defaults `DB_PASSWORD` to `postgres`; consider replacing with `${DB_PASSWORD:}`.
