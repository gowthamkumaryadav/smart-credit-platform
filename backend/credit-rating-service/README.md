# Credit Rating Service

Event-driven credit rating microservice for the **Smart Credit Card Application & Management System** (Student 1).

## Configuration
- **Port:** `8082` (`SERVER_PORT`)
- **Database:** PostgreSQL `credit_rating_db` (`DB_URL`, default `jdbc:postgresql://localhost:5433/credit_rating_db`)
- **Credentials:** Environment variables only (`DB_USERNAME`, `DB_PASSWORD` — no hardcoded password)
- **Kafka Consumer Topic:** `application-submitted` (group `credit-rating-service-group`, DLT `application-submitted-dlt`)
- **Kafka Producer Topic:** `credit-score-calculated` (plain JSON, no `__TypeId__` header)

## Credit Rating Business Rules
First checks `credit_scores` for an existing score for the `customerId`. If present, reuses it. Otherwise calculates and persists:
```java
if (existingCardCount >= 2) {
    return 300;
} else if (annualSalary.compareTo(new BigDecimal("200000")) > 0) {
    return 500;
} else if (annualSalary.compareTo(new BigDecimal("50000")) >= 0) {
    return 150;
} else {
    return 50;
}
```

## Kafka Event Contracts

### Consumed — `application-submitted`
```json
{
  "applicationId": "APP-1001ABCD",
  "customerId": 101,
  "annualSalary": 250000,
  "existingCardCount": 0,
  "eventType": "APPLICATION_SUBMITTED"
}
```

### Produced — `credit-score-calculated`
```json
{
  "applicationId": "APP-1001ABCD",
  "customerId": 101,
  "creditScore": 500
}
```

## Duplicate Handling & Reliability
- Duplicate `application-submitted` deliveries for the same `applicationId` are recorded in `processed_application_events` and ignored idempotently across restarts.
- `enable-auto-commit=false`, `ack-mode=record`, and `ErrorHandlingDeserializer` prevent silent acknowledgement of failed records.
- Invalid payloads (`IllegalArgumentException`) and deserialization errors fail fast to `application-submitted-dlt`; transient errors retry twice (1-second fixed backoff) before routing to the DLT.
- **Limitation:** PostgreSQL commit and Kafka publish are **not atomic** without a Transactional Outbox. Producer failures are logged clearly as errors and exposed via the returned `CompletableFuture`.

## Build, Test & Run
Using the existing Maven Wrapper from the repository root:
```powershell
# Build & test
.\backend\application-service\mvnw.cmd -f backend/credit-rating-service/pom.xml -B clean test package

# Run (prompting securely for PostgreSQL password)
$sec = Read-Host "Enter PostgreSQL password for postgres" -AsSecureString
$env:DB_URL="jdbc:postgresql://localhost:5433/credit_rating_db"
$env:DB_USERNAME="postgres"
$env:DB_PASSWORD=[Runtime.InteropServices.Marshal]::PtrToStringAuto([Runtime.InteropServices.Marshal]::SecureStringToBSTR($sec))
Remove-Variable sec
$env:KAFKA_BOOTSTRAP_SERVERS="localhost:9092"
.\backend\application-service\mvnw.cmd -f backend/credit-rating-service/pom.xml spring-boot:run
```

## Health Check
```text
GET http://localhost:8082/actuator/health
```
