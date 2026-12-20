# ReviewLens backend

Spring Boot REST API. Requires JDK 21, Maven is downloaded by the wrapper.

```
./mvnw spring-boot:run
./mvnw test
```

On Windows use `mvnw.cmd`. The API starts on http://localhost:8080, check it with `GET /health`.

## Packages

| Package | Contents |
|---|---|
| `controller` | REST endpoints |
| `service` | business rules and transactions |
| `repository` | database access |
| `model` | JPA entities and enums |
