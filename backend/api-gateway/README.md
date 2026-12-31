# API Gateway

Reactive API Gateway microservice for the **Smart Credit Card Application & Management System** (Student 1).

## Purpose
Serves as the single entry point on port `8080`, routing frontend and client requests to backend microservices while applying centralized CORS and HTTP timeout policies.

## Technology Stack
- Java 17
- Spring Boot `3.4.2`
- Spring Cloud `2024.0.1` (`spring-cloud-starter-gateway`, reactive WebFlux/Netty stack — no Spring MVC)
- Spring Boot Actuator

## Route Mappings
Incoming request paths are preserved verbatim (no prefix stripping or rewriting).

| Route ID | Path Predicate | Target URI Environment Variable | Default URI |
| :--- | :--- | :--- | :--- |
| `application-service` | `/api/applications/**` | `APPLICATION_SERVICE_URL` | `http://localhost:8081` |
| `internal-customer-service` | `/internal/customers/**` | `APPLICATION_SERVICE_URL` | `http://localhost:8081` |
| `card-service` | `/api/cards/**` | `CARD_SERVICE_URL` | `http://localhost:8083` |
| `card-service-v1` | `/api/v1/cards/**` | `CARD_SERVICE_URL` | `http://localhost:8083` |

## CORS Configuration
Configured centrally via `spring.cloud.gateway.globalcors`:
- **Allowed Origins:** `http://localhost:5173`, `http://localhost:3000` (override with `CORS_ALLOWED_ORIGINS`; explicit origins only, never `*`)
- **Allowed Methods:** `GET`, `POST`, `PUT`, `PATCH`, `DELETE`, `OPTIONS`
- **Allowed Headers:** `*`
- **Allow Credentials:** `true` (paired strictly with explicit origins)
- **Preflight Cache (`maxAge`):** `3600` seconds
- **Deduplication:** `DedupeResponseHeader` filter retains unique `Access-Control-Allow-Origin` and `Access-Control-Allow-Credentials` headers.

## Environment Variables
| Variable | Default | Description |
| :--- | :--- | :--- |
| `GATEWAY_PORT` | `8080` | HTTP server port |
| `APPLICATION_SERVICE_URL` | `http://localhost:8081` | Base URL for Application Service |
| `CARD_SERVICE_URL` | `http://localhost:8083` | Base URL for Card Service (Student 2) |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173,http://localhost:3000` | Comma-separated allowed frontend origins |
| `GATEWAY_CONNECT_TIMEOUT_MS` | `3000` | Downstream connection timeout (ms) |
| `GATEWAY_RESPONSE_TIMEOUT` | `10s` | Downstream response timeout |

## Build & Test
Using the existing Maven Wrapper from the repository root:
```powershell
# Windows PowerShell
.\backend\application-service\mvnw.cmd -f backend/api-gateway/pom.xml -B clean test package

# macOS / Linux
./backend/application-service/mvnw -f backend/api-gateway/pom.xml -B clean test package
```

## Run
From the repository root:
```powershell
# Windows PowerShell
$env:GATEWAY_PORT="8080"
$env:APPLICATION_SERVICE_URL="http://localhost:8081"
$env:CARD_SERVICE_URL="http://localhost:8083"
.\backend\application-service\mvnw.cmd -f backend/api-gateway/pom.xml spring-boot:run

# macOS / Linux
GATEWAY_PORT=8080 \
APPLICATION_SERVICE_URL=http://localhost:8081 \
CARD_SERVICE_URL=http://localhost:8083 \
./backend/application-service/mvnw -f backend/api-gateway/pom.xml spring-boot:run
```

## Health Check
```text
GET http://localhost:8080/actuator/health
```
