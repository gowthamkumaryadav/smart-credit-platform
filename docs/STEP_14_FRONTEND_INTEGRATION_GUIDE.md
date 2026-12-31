# Step 14 — React Frontend Integration & Compatibility Guide

Inspected Student 3's frontend directly on `origin/main:frontend/` (identical to `origin/feature/react-frontend:frontend/`) and Student 2's Card Service on `origin/main:backend/card-service/`. No Student 2 or Student 3 files were modified.

---

## 1. Frontend & Application Service Compatibility

| Workflow / Endpoint | Frontend (`origin/main:frontend/src/services/api.js`) | Student 1 Backend (`application-service` `:8081`) | Status |
| :--- | :--- | :--- | :--- |
| Submit Application | `POST /api/applications` with `{ firstName, lastName, email, employmentStatus, annualSalary, existingCardCount, identityDocumentType, identityDocumentNumber }`; expects `applicationId` | Exact field match; returns `201 Created` `{ applicationId, status, message }` | **Compatible** (1 minor validation edge case: see below) |
| Get Application Status | `GET /api/applications/{id}`; polls every `1800ms` while `PROCESSING`/`PENDING`/`SUBMITTED`; reads `status`, `creditScore`, `cardType`, `creditLimit` | Exact match; returns `200 OK` `ApplicationDetailsResponse` without `identityDocumentNumber` | **Compatible** |
| Get Customer Applications | Not called yet (uses `sessionStorage` to remember IDs) | `GET /api/applications/customer/{email}` implemented and Gateway-routed | **Available (unused by UI)** |
| Validation edge case | `src/utils/validation.js` allows `annualSalary == 0` (`< 0` rejected) | `@DecimalMin(value = "0.0", inclusive = false)` rejects `0` with `400 Bad Request` | **Minor mismatch** (flag for Student 3) |
| Validation error display | `errorMessage()` displays only `data.message` (`"Validation failed for one or more fields"`) | Returns `data.message` + `data.validationErrors` map | **UX improvement** (flag for Student 3) |

---

## 2. Gateway & Vite Proxy Compatibility
- **Vite dev server (`origin/main:frontend/vite.config.js`):** port `5173` (`strictPort: true`), proxies `/api` → `http://localhost:8080` (`changeOrigin: true`).
- **Gateway (`backend/api-gateway`, port `8080`):**
  - CORS allows `http://localhost:5173` and `http://localhost:3000`.
  - Routes (paths preserved verbatim):
    - `/api/applications/**` → `${APPLICATION_SERVICE_URL:http://localhost:8081}`
    - `/internal/customers/**` → `${APPLICATION_SERVICE_URL:http://localhost:8081}`
    - `/api/cards/**` → `${CARD_SERVICE_URL:http://localhost:8083}`
    - `/api/v1/cards/**` → `${CARD_SERVICE_URL:http://localhost:8083}`
- **Frontend mode switch:** `frontend/.env.example` defaults to `VITE_API_MODE=demo`. Set `VITE_API_MODE=gateway` (leave `VITE_API_BASE_URL` empty to use the Vite `/api` proxy) when running against the live Gateway.

---

## 3. Card API Mismatches (Requires Team Alignment — Do Not Fake)

| Feature | Student 3 Frontend (`api.js` / `SetupPin.jsx`) | Student 2 Card Service (`origin/main:backend/card-service`) | Status |
| :--- | :--- | :--- | :--- |
| Claim initial credentials | `POST /api/cards/credentials` → expects `{ cardNumber, initialPin }` | **Not implemented** (only hashed card number + `maskedCardNumber` stored) | **Incompatible** |
| Set / change PIN | `POST /api/cards/pin/change` with card/doc/initialPin/newPin/confirmPin | `POST /api/v1/cards/{cardId}/pin` (`X-Customer-Id` header, `{ pin }`) | **Incompatible** |
| Activate card | Not called by frontend | `POST /api/v1/cards/{cardId}/activate` (`X-Customer-Id` header, `{ pin }`) | **Incompatible** |
| Card lookup / `pinChanged` | `Dashboard.jsx` reads `data.pinChanged` from `GET /api/applications/{id}` | No `GET` card endpoint; `pinChanged` not returned by Application Service | **Gap** |

---

## 4. Local Run Commands (Once Branches Are Merged)

```powershell
# 1. Start Application Service (:8081)
cd backend/application-service
$env:DB_URL="jdbc:postgresql://localhost:5432/application_db"
$env:DB_USERNAME="postgres"
$env:DB_PASSWORD="your_local_password"
$env:KAFKA_BOOTSTRAP_SERVERS="localhost:9092"
.\mvnw.cmd spring-boot:run

# 2. Start API Gateway (:8080) — from repo root
.\backend\application-service\mvnw.cmd -f backend/api-gateway/pom.xml spring-boot:run

# 3. Start React Frontend (:5173) — once origin/main is merged
cd frontend
# Create frontend/.env with VITE_API_MODE=gateway
npm install
npm run dev
```

---

## 5. Remaining Blockers
1. **Student 2 (`card-service`):** Missing Credit Rating Service, `spring-kafka`, `application-submitted` consumer, `card-decision-completed` producer, and `POST /internal/customers/verify` client.
2. **Student 2 ↔ Student 3 Card API Alignment:** Reconcile `/api/cards/credentials` & `/api/cards/pin/change` vs `/api/v1/cards/{cardId}/activate` & `/api/v1/cards/{cardId}/pin`, plus `pinChanged` status reporting.
3. **Student 3 minor validation alignment:** Update `annualSalary` check in `validation.js` from `< 0` to `<= 0` and optionally display `data.validationErrors` messages.
4. **Live environment:** PostgreSQL, Kafka, `card-service`, and `frontend/` are not running in an integrated branch yet; `FrontendWorkflowGatewayTest` uses local `HttpServer` stubs to mock `application-service`.
