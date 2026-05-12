# Doodle Mini — Meeting Scheduling Platform

A high-performance mini Doodle service built with **Spring Boot 3** and **Java 21**. Users manage time slots in their personal calendars and schedule meetings on available (FREE) slots.


---

## Running Locally

### Option 1 — Docker Compose (recommended)

```bash
git clone <repo-url>
cd doodle-mini
docker-compose up --build
```

The app will be available at `http://localhost:8080`.

### Option 2 — Maven directly

```bash
./mvnw spring-boot:run
```

> Requires Java 21+. Maven wrapper downloads Maven 3.9.6 automatically on first run.

---

## API Documentation

Interactive Swagger UI: **http://localhost:8080/swagger-ui.html**

Raw OpenAPI JSON: **http://localhost:8080/api-docs**

H2 Console (dev): **http://localhost:8080/h2-console** (JDBC URL: `jdbc:h2:mem:doodledb`)

---

## Running Tests

```bash
./mvnw test
```

Includes:
- **Unit tests** — `TimeSlotServiceTest`, `MeetingServiceTest` with Mockito
- **Integration tests** — `IntegrationTest` covering full happy path, conflict detection, availability aggregation

---

## Project Structure

```
src/
├── main/java/com/doodle/
│   ├── DoodleMiniApplication.java
│   ├── config/          # OpenAPI, DataSeeder
│   ├── controller/      # UserController, TimeSlotController, MeetingController
│   ├── domain/
│   │   ├── enums/       # SlotStatus
│   │   └── model/       # User, Calendar, TimeSlot, Meeting
│   ├── dto/
│   │   ├── request/     # CreateUserRequest, CreateTimeSlotRequest, ...
│   │   └── response/    # UserResponse, TimeSlotResponse, MeetingResponse, ...
│   ├── exception/       # GlobalExceptionHandler, custom exceptions
│   ├── repository/      # Spring Data JPA repositories
│   └── service/         # UserService, TimeSlotService, MeetingService
└── test/java/com/doodle/
    ├── controller/      # IntegrationTest
    └── service/         # TimeSlotServiceTest, MeetingServiceTest
```

---

## Future Considerations:

- **Auth**: Add JWT/OAuth2 — currently no authentication layer
- **PostgreSQL**: Swap H2 for Postgres in `docker-compose.yml` (add a `db` service and update `application.yml`)
- **Flyway**: Add DB migrations for schema versioning
- **Notifications**: Event-driven meeting invites via Spring Events + email/Kafka
- **Recurring slots**: A `RecurrenceRule` on `TimeSlot` generating slots via a scheduler
- **Multi-calendar**: Allow users to own multiple calendars (remove `unique = true` on `owner_id`)
- **Rate limiting**: Bucket4j or Spring Cloud Gateway for API throttling
