# Doodle Mini — Meeting Scheduling Platform

A high-performance mini Doodle service built with **Spring Boot 3** and **Java 21**. Users manage time slots in their personal calendars and schedule meetings on available (FREE) slots.

---

## Architecture Overview

```
┌─────────────┐    REST    ┌──────────────────────────────────────────────┐
│   Client    │ ─────────> │  Spring Boot App (port 8080)                 │
└─────────────┘            │                                              │
                           │  Controllers → Services → Repositories       │
                           │                    ↓                         │
                           │             H2 In-Memory DB                  │
                           └──────────────────────────────────────────────┘
```

### Domain Model

```
User ──(1:1)──> Calendar ──(1:N)──> TimeSlot ──(1:1)──> Meeting
                                                            │
                                                   (N:M) Users (participants)
```

**Key design decisions:**
- `Calendar` is a first-class domain entity (not just a concept) — each user gets exactly one personal calendar on registration.
- `TimeSlot` has a lifecycle: `FREE → BUSY` (manual) or `FREE → BOOKED` (via meeting scheduling). Only `FREE` slots can be converted to meetings.
- Deleting or modifying a `BOOKED` slot is blocked — you must cancel the meeting first.
- Slot overlap detection uses an indexed range query, not a full table scan.
- Bulk index hints on `time_slots` (`calendar_id`, `status`, `start_time + end_time`) support thousands of slots per user efficiently.
- Pagination is applied on all list endpoints to avoid large result sets.
- Spring's RFC 9457 `ProblemDetail` is used for structured error responses.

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

## API Quick Reference

### Users

| Method | Path | Description |
|--------|------|-------------|
| `POST` | `/api/v1/users` | Register user (auto-creates calendar) |
| `GET`  | `/api/v1/users/{userId}` | Get user details |

**Create user:**
```json
POST /api/v1/users
{
  "email": "alice@example.com",
  "name": "Alice Smith"
}
```

---

### Time Slots

All slot endpoints are scoped under a calendar: `/api/v1/calendars/{calendarId}/slots`

| Method   | Path | Description |
|----------|------|-------------|
| `POST`   | `/slots` | Create a new FREE time slot |
| `GET`    | `/slots` | List slots (filter by `status`, paginated) |
| `GET`    | `/slots/{slotId}` | Get a single slot |
| `PATCH`  | `/slots/{slotId}` | Update time range or status (FREE/BUSY) |
| `DELETE` | `/slots/{slotId}` | Delete a FREE or BUSY slot |
| `GET`    | `/slots/availability?from=...&to=...` | Aggregated free/busy view |

**Create slot:**
```json
POST /api/v1/calendars/1/slots
{
  "startTime": "2025-06-10T09:00:00",
  "endTime":   "2025-06-10T10:00:00"
}
```

**Mark as busy:**
```json
PATCH /api/v1/calendars/1/slots/5
{
  "status": "BUSY"
}
```

**Query availability:**
```
GET /api/v1/calendars/1/slots/availability?from=2025-06-10T08:00:00&to=2025-06-10T18:00:00
```
```json
{
  "calendarId": 1,
  "from": "2025-06-10T08:00:00",
  "to": "2025-06-10T18:00:00",
  "totalSlots": 3,
  "freeSlots": 2,
  "busySlots": 1,
  "bookedSlots": 0,
  "slots": [...]
}
```

---

### Meetings

| Method   | Path | Description |
|----------|------|-------------|
| `POST`   | `/api/v1/meetings` | Schedule a meeting on a FREE slot |
| `GET`    | `/api/v1/meetings/{meetingId}` | Get meeting details |
| `GET`    | `/api/v1/meetings/organizer/{userId}` | List meetings by organizer |
| `DELETE` | `/api/v1/meetings/{meetingId}` | Cancel meeting (slot returns to FREE) |

**Schedule meeting:**
```json
POST /api/v1/meetings
{
  "timeSlotId": 5,
  "organizerId": 1,
  "title": "Q3 Planning",
  "description": "Quarterly review and planning session",
  "participantIds": [2, 3]
}
```

---

## Error Handling

All errors follow RFC 9457 `ProblemDetail` format:

```json
{
  "type": "/errors/slot-conflict",
  "title": "Time Slot Conflict",
  "status": 409,
  "detail": "A time slot already exists overlapping with the requested time range",
  "timestamp": "2025-06-01T09:00:00Z"
}
```

| HTTP Status | Scenario |
|-------------|----------|
| `400` | Validation error, bad time range, duration < 15 min |
| `404` | Resource not found |
| `409` | Overlapping time slot |
| `422` | Invalid operation (e.g. modifying a BOOKED slot) |

---

## Metrics & Observability

| Endpoint | Description |
|----------|-------------|
| `GET /actuator/health` | App health |
| `GET /actuator/metrics` | All metrics |
| `GET /actuator/prometheus` | Prometheus scrape endpoint |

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

## What Could Be Extended (Production Considerations)

- **Auth**: Add JWT/OAuth2 — currently no authentication layer
- **PostgreSQL**: Swap H2 for Postgres in `docker-compose.yml` (add a `db` service and update `application.yml`)
- **Flyway**: Add DB migrations for schema versioning
- **Notifications**: Event-driven meeting invites via Spring Events + email/Kafka
- **Recurring slots**: A `RecurrenceRule` on `TimeSlot` generating slots via a scheduler
- **Multi-calendar**: Allow users to own multiple calendars (remove `unique = true` on `owner_id`)
- **Rate limiting**: Bucket4j or Spring Cloud Gateway for API throttling
