# Application Service

Spring Boot microservice for the **Smart Credit Card Application & Management System** (Student 1).

## Requirements
- Java 17 (compatible with Java 17+)
- PostgreSQL (default URL: `jdbc:postgresql://localhost:5432/application_db`)
- Apache Kafka (default bootstrap server: `localhost:9092`)

> Maven does **not** need to be installed globally — use the included Maven Wrapper (`./mvnw` or `mvnw.cmd`).

## Environment Variables
| Variable | Default | Description |
| :--- | :--- | :--- |
| `SERVER_PORT` | `8081` | HTTP server port |
| `DB_URL` | `jdbc:postgresql://localhost:5432/application_db` | PostgreSQL JDBC URL |
| `DB_USERNAME` | `postgres` | PostgreSQL username |
| `DB_PASSWORD` | *(empty)* | PostgreSQL password (never hardcode credentials) |
| `JPA_DDL_AUTO` | `update` | Hibernate DDL mode for development |
| `SHOW_SQL` | `false` | Log generated SQL statements |
| `KAFKA_BOOTSTRAP_SERVERS` | `localhost:9092` | Kafka broker address |
| `KAFKA_TOPIC_APPLICATION_SUBMITTED` | `application-submitted` | Topic for submitted application events |
| `KAFKA_CONSUMER_GROUP_ID` | `application-service-group` | Consumer group ID |
| `KAFKA_TOPIC_CARD_DECISION` | `card-decision-completed` | Topic for card decision events |
| `KAFKA_TOPIC_CARD_DECISION_DLT` | `card-decision-completed-dlt` | Dead letter topic for failed records |

## Kafka Producer Setup & Event Contract
Start a local single-node Kafka broker (Docker KRaft example):
```powershell
docker run --name smartcredit-kafka `
  -p 9092:9092 `
  -e KAFKA_NODE_ID=1 `
  -e KAFKA_PROCESS_ROLES=broker,controller `
  -e KAFKA_LISTENERS=PLAINTEXT://0.0.0.0:9092,CONTROLLER://0.0.0.0:9093 `
  -e KAFKA_ADVERTISED_LISTENERS=PLAINTEXT://localhost:9092 `
  -e KAFKA_CONTROLLER_LISTENER_NAMES=CONTROLLER `
  -e KAFKA_LISTENER_SECURITY_PROTOCOL_MAP=CONTROLLER:PLAINTEXT,PLAINTEXT:PLAINTEXT `
  -e KAFKA_CONTROLLER_QUORUM_VOTERS=1@localhost:9093 `
  -e KAFKA_OFFSETS_TOPIC_REPLICATION_FACTOR=1 `
  -e KAFKA_TRANSACTION_STATE_LOG_REPLICATION_FACTOR=1 `
  -e KAFKA_TRANSACTION_STATE_LOG_MIN_ISR=1 `
  -e KAFKA_AUTO_CREATE_TOPICS_ENABLE=true `
  -d apache/kafka:3.9.0
```

After a successful `POST /api/applications` commit, `ApplicationEventProducer` asynchronously publishes JSON (no Spring `__TypeId__` header) keyed by `applicationId` to `application-submitted`:
```json
{
  "applicationId": "APP-1001ABCD",
  "customerId": 101,
  "annualSalary": 250000,
  "existingCardCount": 0,
  "eventType": "APPLICATION_SUBMITTED"
}
```

> **Reliability Limitation:** PostgreSQL persistence and Kafka publishing are **not atomic** in this step (no Transactional Outbox table yet). The event is triggered in `afterCommit`, and publishing failures are logged as errors without falsely claiming delivery. If the broker is unreachable or the process crashes after DB commit, the event can be missed unless a Transactional Outbox or reconciliation job is added later.

## Kafka Consumer & Decision Event Contract
`CardDecisionConsumer` listens to `card-decision-completed` (group `application-service-group`) and deserializes plain JSON directly into `CardDecisionCompletedEvent` without requiring shared Java package names or `__TypeId__` headers (`spring.json.use.type.headers=false`).

Expected JSON payload (allowed decision statuses: `APPROVED`, `DOCUMENTS_REQUIRED`, `REJECTED`, `FAILED`):
```json
{
  "applicationId": "APP-1001ABCD",
  "status": "APPROVED",
  "creditScore": 500,
  "cardType": "PLATINUM",
  "creditLimit": 40000
}
```

### Idempotency & Error Handling
- **Exact duplicate events** (same status, creditScore, cardType, creditLimit) are ignored cleanly without mutating the database.
- **Conflicting replays** against terminal statuses (`APPROVED`, `REJECTED`, `FAILED`) are logged as warnings and ignored so completed decisions are never corrupted.
- **Valid progression:** `PROCESSING` can transition to any decision status; `DOCUMENTS_REQUIRED` can transition to `APPROVED`, `REJECTED`, or `FAILED`.
- **Retries & DLT:** `enable-auto-commit=false` and `ack-mode=record` ensure failed records are not acknowledged as successful. `ErrorHandlingDeserializer` wraps JSON deserialization, and `DefaultErrorHandler` retries transient failures 2 times (1-second fixed backoff) before routing unrecoverable records to `card-decision-completed-dlt`. `IllegalArgumentException` (invalid status/payload) fails fast directly to the DLT.

## Build
```powershell
# Windows
.\mvnw.cmd clean package

# macOS / Linux
./mvnw clean package
```

## Run
```powershell
# Windows PowerShell
$env:DB_URL="jdbc:postgresql://localhost:5432/application_db"
$env:DB_USERNAME="postgres"
$env:DB_PASSWORD="your_local_password"
$env:KAFKA_BOOTSTRAP_SERVERS="localhost:9092"
.\mvnw.cmd spring-boot:run

# macOS / Linux
DB_URL=jdbc:postgresql://localhost:5432/application_db \
DB_USERNAME=postgres \
DB_PASSWORD=your_local_password \
KAFKA_BOOTSTRAP_SERVERS=localhost:9092 \
./mvnw spring-boot:run
```

## Health Check
```text
GET http://localhost:8081/actuator/health
```

## Internal Customer Identity Verification API
Intended for internal microservice-to-microservice calls (such as Student 2's Card Service). Kept separate from public `/api/applications` endpoints.

- **Endpoint:** `POST /internal/customers/verify`
- **Status Codes:** `200 OK` for both verified and non-matching/unknown customers; `400 Bad Request` for missing/invalid request fields.
- **Privacy:** Never returns `identityDocumentNumber` and omits `customerId` when `verified` is `false`.

**Request Example:**
```json
{
  "email": "gowtham@example.com",
  "identityDocumentType": "PASSPORT",
  "identityDocumentNumber": "DEMO12345"
}
```

**Response Example (`verified = true`):**
```json
{
  "verified": true,
  "customerId": 101,
  "message": "Customer identity verified successfully"
}
```

**Response Example (`verified = false`):**
```json
{
  "verified": false,
  "message": "Customer identity could not be verified"
}
```

## Standard Error Response Format
`GlobalExceptionHandler` (`@RestControllerAdvice`) returns consistent JSON for all REST errors and never exposes stack traces, SQL details, or identity document numbers:
```json
{
  "timestamp": "2026-12-31T06:50:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed for one or more fields",
  "path": "/api/applications",
  "validationErrors": {
    "email": "Email must be a valid email address"
  }
}
```

| HTTP Status | Meaning |
| :--- | :--- |
| `400 Bad Request` | Bean validation failure, malformed JSON, invalid parameter type, or invalid business operation |
| `404 Not Found` | Application, customer, or route not found |
| `409 Conflict` | Customer identity mismatch on existing email or database integrity conflict |
| `500 Internal Server Error` | Unexpected server error (details logged server-side only) |

## Kafka Failure Handling & Known Reliability Limitations
- **Producer (`ApplicationEventProducer`):** Triggered in `afterCommit` after PostgreSQL persistence. Both asynchronous broker failures and synchronous `KafkaTemplate.send(...)` exceptions are logged as `ERROR` and returned via a failed `CompletableFuture` (never swallowed or falsely reported as delivered).
- **Consumer (`CardDecisionConsumer` / `KafkaConfig`):** Uses `enable-auto-commit=false`, `ack-mode=record`, and `ErrorHandlingDeserializer`. `IllegalArgumentException` and deserialization failures route directly to `card-decision-completed-dlt` without unnecessary retries; transient errors retry twice (1-second fixed backoff) before routing to the DLT.
- **Transactional Outbox Limitation & Recovery:** PostgreSQL commit and Kafka publishing are not atomic without a Transactional Outbox table. If the broker is down or the process crashes after commit, applications remain in `PROCESSING` until a recovery/reconciliation job republishes missing `application-submitted` events (or a Transactional Outbox table and poller are added in a future enhancement).
