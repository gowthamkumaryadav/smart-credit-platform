# API Gateway

Reactive API Gateway microservice for the **Smart Credit Card Application & Management System** (Student 1).

## Purpose
Serves as the single entry point on port `8080` for frontend and client requests before routing them to backend microservices (route definitions are configured in Step 12).

## Technology Stack
- Java 17
- Spring Boot `3.4.2`
- Spring Cloud `2024.0.1` (`spring-cloud-starter-gateway`, reactive WebFlux/Netty stack — no Spring MVC)
- Spring Boot Actuator

## Environment Variables
| Variable | Default | Description |
| :--- | :--- | :--- |
| `GATEWAY_PORT` | `8080` | HTTP server port |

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
.\backend\application-service\mvnw.cmd -f backend/api-gateway/pom.xml spring-boot:run

# macOS / Linux
GATEWAY_PORT=8080 ./backend/application-service/mvnw -f backend/api-gateway/pom.xml spring-boot:run
```

## Health Check
```text
GET http://localhost:8080/actuator/health
```
