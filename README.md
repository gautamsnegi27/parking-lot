# Parking Lot — LLD Solution

A production-grade Spring Boot implementation of a multi-lot Parking Lot system, designed during a Senior Engineer LLD interview simulation.

---

## Design Decisions

### Entity Model
- **`Booking` and `Ticket` are separate entities** — a Booking is a promise (can expire/be cancelled before arrival); a Ticket is a billing record. Conflating them pollutes both concerns.
- **`SpotGateDistance` mapping table** — normalises spot proximity per gate. A spot's "distance" is gate-dependent, so it lives in a join table rather than on the spot itself.
- **`@Version` on `ParkingSpot` and `Booking`** — optimistic locking as a safety net against concurrent double-assignment.
- **Idempotency key on `Booking`** — safe for client retries on timeout; same key returns the existing booking instead of creating a duplicate.

### Concurrency Strategy
| Scenario | Strategy |
|---|---|
| Walk-in gate entry | `@Lock(PESSIMISTIC_WRITE)` — `SELECT FOR UPDATE` on nearest available spot |
| Pre-booking creation | Redis distributed lock (Redisson) on `spot-lock:{spotId}` with watchdog |
| High-volume pre-bookings | Queue-based (Kafka/SQS) — serialize writes per lot, no lock contention |
| Booking expiry job (clustered) | ShedLock via Redis — only one instance runs the job at a time |

### Design Patterns
| Pattern | Where |
|---|---|
| **Strategy** | `PricingStrategy` — flat hourly rate, swappable |
| **Decorator** | `SurgePricingDecorator` — wraps any strategy, stackable at runtime |
| **Factory** | `PricingStrategyFactory` — builds the decorator chain |
| **State Machine** | `SpotStatusMachine` — enforces valid `SpotStatus` transitions with a guard |
| **Observer** | `ParkingEvents` + `ParkingEventListener` — post-entry/exit/booking events |

### Observer Safety
All event listeners use `@TransactionalEventListener(phase = AFTER_COMMIT)` and `@Async`. This means:
- Listeners only fire once the DB write is durably committed — no phantom events on rollback
- Listener failures (e.g. SMS send fails) never roll back the ticket or booking transaction

---

## Project Structure

```
src/main/java/com/parkinglot/
├── model/
│   ├── enums/          SpotStatus (with transition guard), SpotType, BookingStatus, TicketStatus, GateType
│   ├── ParkingLot.java
│   ├── Floor.java
│   ├── ParkingSpot.java     ← @Version for optimistic locking
│   ├── Gate.java
│   ├── SpotGateDistance.java
│   ├── Vehicle.java
│   ├── Booking.java         ← @Version + idempotency key
│   ├── Ticket.java
│   └── WaitlistEntry.java
├── repository/
│   ├── ParkingSpotRepository.java   ← PESSIMISTIC_WRITE queries
│   ├── BookingRepository.java
│   ├── TicketRepository.java
│   ├── VehicleRepository.java
│   └── WaitlistEntryRepository.java
├── service/
│   ├── PricingStrategy.java          ← Strategy interface
│   ├── FlatHourlyPricingStrategy.java
│   ├── SurgePricingDecorator.java    ← Decorator
│   ├── PricingStrategyFactory.java   ← Factory
│   ├── SurgeConfig.java              ← AtomicReference, thread-safe
│   ├── SpotStatusMachine.java        ← State Machine
│   ├── BookingService.java           ← Redis lock + idempotency
│   ├── GateEntryService.java         ← Walk-in + pre-booked entry
│   ├── GateExitService.java          ← Fare calculation + spot release
│   └── BookingExpiryJob.java         ← @Scheduled + @SchedulerLock
├── event/
│   ├── ParkingEvents.java            ← Domain event classes
│   └── ParkingEventListener.java     ← @TransactionalEventListener AFTER_COMMIT
├── controller/
│   ├── BookingController.java
│   ├── GateController.java
│   └── AdminController.java
├── config/
│   └── AppConfig.java                ← Redisson + ShedLock + Async
└── exception/
    ├── GlobalExceptionHandler.java
    └── *.java
```

---

## API Reference

### Gate Operations
| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/v1/gates/entry` | Vehicle arrives — assign spot, issue ticket |
| `POST` | `/api/v1/gates/exit/{ticketId}` | Vehicle exits — calculate fare, release spot |

### Bookings
| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/v1/bookings` | Create pre-booking (pass `X-Idempotency-Key` header for safe retries) |
| `DELETE` | `/api/v1/bookings/{bookingId}` | Cancel booking — releases spot immediately |

### Admin
| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/v1/admin/surge/activate?multiplier=1.5` | Enable surge pricing |
| `POST` | `/api/v1/admin/surge/deactivate` | Disable surge pricing |
| `GET` | `/api/v1/admin/availability/{lotId}` | Live spot counts per vehicle type |

---

## Running Locally

**Prerequisites:** Java 17, PostgreSQL, Redis

```bash
# Start dependencies
docker run -d -p 5432:5432 -e POSTGRES_DB=parking_lot -e POSTGRES_PASSWORD=postgres postgres:15
docker run -d -p 6379:6379 redis:7

# Run
./mvnw spring-boot:run
```

---

## Key Production Considerations

- **DB connection pool** — HikariCP tuned to 20 max connections with a 3s timeout; gate terminals fail fast rather than queuing indefinitely
- **Lock timeout** — PostgreSQL `lockTimeout=5000ms` prevents gate terminals from hanging on `SELECT FOR UPDATE` contention
- **Expiry job** — `BookingExpiryJob` processes expired bookings in batches of 500 per transaction; safe on crash recovery even after extended downtime
- **Waitlist** — on vehicle exit, `VehicleExitEvent` triggers `WaitlistEntryRepository.findFirstWaiting()` and notifies the next driver in queue
- **Surge pricing** — toggled live via admin API; no restart needed; `SurgeConfig` uses `volatile` + `AtomicReference` for thread-safe reads
