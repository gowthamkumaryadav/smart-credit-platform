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
