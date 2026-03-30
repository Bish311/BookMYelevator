# BookMyShow — Design Document

---

## 1. System Overview

BookMyShow is a movie ticket booking system that allows users to search for movies playing in their city, browse available showtimes, select seats, and complete a booking with payment. The system is designed as a single-process, in-memory application that demonstrates core object-oriented design principles and concurrency control. The central invariant of the system is that no seat can ever be double-booked — once a user locks a seat, no other user can claim it until that lock either converts to a confirmed booking or expires. The system is built entirely in pure Java with no external frameworks, databases, or build tools, making the design decisions and trade-offs the focus rather than infrastructure.

### Architecture

```
    ┌──────────────────────────────────────────────────────────────┐
    │                         Main.java                           │
    │                    (Demo / Entry Point)                      │
    └──────────┬──────────────┬──────────────┬────────────────────┘
               │              │              │
    ┌──────────▼──────┐ ┌─────▼──────┐ ┌─────▼──────────┐
    │  SearchService  │ │ ShowService │ │ BookingService  │
    │  (read-only     │ │ (creates   │ │ (locks, books,  │
    │   queries)      │ │  shows)    │ │  cancels)       │
    └────────┬────────┘ └─────┬──────┘ └──┬──────┬──────┘
             │                │           │      │
             │          ┌─────▼──────┐    │   ┌──▼──────────┐
             │          │ Pricing    │    │   │ Notification│
             │          │ Strategy   │    │   │ Observers   │
             │          └────────────┘    │   └─────────────┘
             │                            │
    ┌────────▼────────────────────────────▼──────────────────┐
    │                  InMemoryDataStore                      │
    │        (ConcurrentHashMap-backed singleton)             │
    └────────────────────────┬───────────────────────────────┘
                             │
    ┌────────────────────────▼───────────────────────────────┐
    │                  SeatLockManager                       │
    │     (synchronized blocks + ScheduledExecutorService)   │
    └────────────────────────────────────────────────────────┘
```

- **Language:** Java 17+ (uses `List.of()`, streams, lambdas)
- **Storage:** In-memory `ConcurrentHashMap` collections — no database, no persistence
- **Concurrency:** `synchronized` blocks on the `Show` object as the monitor; background daemon for lock expiry
- **External Dependencies:** None — compile with `javac`, run with `java`
- **Assumptions:** Single JVM process, all data resets on restart, payment is always simulated as successful

---

## 2. Domain Model

The domain model is split into two distinct layers: the physical layer and the transactional layer. The physical layer represents things that exist permanently in the real world — cities, cinemas, screens, and the physical seats bolted to the floor. These entities are immutable after construction and shared across all shows. The transactional layer represents things that change per showing — the ShowSeat joins a physical Seat to a specific Show and carries mutable state (available, locked, or booked) along with a price computed at show-creation time. This separation is the architectural cornerstone: the physical Seat never changes, but the ShowSeat for Tuesday's 7 PM Inception can be locked, booked, or expired independently of Thursday's 9 PM showing.

### Class Diagram

```
    City
     └──* Cinema
            └──* Screen
                   └──* Seat  (physical, immutable)
                         │
                         │  1 Seat : N ShowSeats (one per Show)
                         │
    Movie ──────────┐    │
                    │    │
                    ▼    ▼
                   Show ◄────────── Show.Builder
                    │
                    └──* ShowSeat  (transactional, MUTABLE)
                          │
                          │
                    ┌─────▼─────┐
                    │  Booking  │◄────── Booking.Builder
                    └─────┬─────┘
                          │
                          ▼
                       Payment

    Legend:
      ──*   one-to-many composition
      ──►   association / dependency
      ◄──   created by
```

- **Immutable entities:** User, Movie, Seat, Screen, Cinema, City — all fields are `final`, set at construction, no setters
- **Mutable entities:** ShowSeat (`status`, `lockTimestamp`, `show` reference) and Booking (`status`) — these are the only classes with setters
- **Builder pattern:** `Show` and `Booking` use inner static Builder classes because they have 5+ constructor parameters; the builder enforces required fields and throws `IllegalStateException` on missing ones
- **Defensive copies:** Screen, Cinema, City, Show, and Booking wrap their internal lists with `Collections.unmodifiableList(new ArrayList<>(input))` to prevent external mutation
- **ID generation:** Prefixed `AtomicInteger` counters produce human-readable IDs (`BKG-001`, `SHW-003`, `SST-00017`) for clean demo output

---

## 3. Booking Flow

The booking flow is a multi-step transactional process that begins when a user selects seats for a specific show and ends with either a confirmed ticket or a full rollback. The critical challenge is the window between seat selection and payment completion — during this window, the selected seats must be temporarily held so no other user can claim them, but they must also be released if the payment does not complete within the allowed time. The flow is orchestrated by BookingServiceImpl, which coordinates with SeatLockManager for atomic locking, PaymentServiceImpl for payment processing, and a list of BookingObserver instances for post-confirmation notifications.

### Flow

```
    User selects seats
         │
         ▼
    ┌─────────────┐     ┌──────────────────┐
    │ Lock Seats  │────►│  All Available?  │
    └─────────────┘     └────────┬─────────┘
                           Yes ──┤── No
                                 │    │
                    ┌────────────▼┐   ▼
                    │   LOCKED    │  Throw SeatNotAvailableException
                    │  (10 min)   │  (no seats are locked — all-or-nothing)
                    └──────┬──────┘
                           │
                   ┌───────▼───────┐
                   │ Process Pay   │
                   └───┬───────┬───┘
                  OK ──┤       ├── FAIL
                       │       │
              ┌────────▼──┐  ┌─▼──────────┐
              │  BOOKED   │  │  AVAILABLE  │
              │ + Notify  │  │ (rollback)  │
              └───────────┘  └────────────┘
```

- Seat locking is **all-or-nothing**: if 3 seats are selected and 1 is already taken, none are locked and a `SeatNotAvailableException` is thrown
- The lock window is **10 minutes**, enforced by a background daemon thread running every 30 seconds
- Selected seats are **sorted by ID** before locking to prevent deadlocks (canonical lock ordering)
- A **defensive copy** of the seat list is made before passing to `SeatLockManager` because the list from `Show.getShowSeats()` is unmodifiable
- Booking creation checks that the show has not already started (`startTime.isBefore(now)` → reject)
- Payment failure or timeout triggers a full rollback: all locked seats return to AVAILABLE, booking status set to CANCELLED
- Notification (email/SMS) fires **only** after booking status reaches CONFIRMED via the Observer pattern

---

## 4. Concurrency Control

Concurrency is the defining challenge of a ticket booking system. When two users simultaneously attempt to book the same seat for the same show, exactly one must succeed and the other must fail cleanly with no side effects. Our approach uses Java's built-in `synchronized` keyword on the Show object as the monitor lock, which means all seat operations on the same show are serialized while operations on different shows proceed in parallel. This is a deliberate granularity choice — locking at the system level would be too coarse (blocking unrelated shows), while locking at the individual seat level would be too fine (risking partial locks and complex deadlock scenarios).

### Lock Lifecycle

```
    Thread A arrives                Thread B arrives
         │                              │
         ▼                              │
    ┌────────────┐                      │
    │ synchronized(show) {              │ (blocked — waiting for monitor)
    │   check all seats AVAILABLE       │
    │   set all to LOCKED               │
    │   set lockTimestamp = now         │
    │ }                                 │
    └────────────┘                      │
         │                              ▼
         │                    ┌──────────────────┐
         │                    │ synchronized(show) {
         │                    │   check seats...
         │                    │   seat is LOCKED!
         │                    │   throw SeatNotAvailableException
         │                    │ }
         │                    └──────────────────┘
         │
    ┌────▼────────┐
    │ Payment OK  │
    │ confirm()   │
    └─────────────┘
         │
    ┌────▼────────────────────────┐
    │ synchronized(show) {       │
    │   set all seats to BOOKED  │
    │ }                          │
    └────────────────────────────┘


    ── Meanwhile, in the background ──

    ┌──────────────────────────────────────┐
    │ ScheduledExecutorService (30s loop)  │
    │                                      │
    │ for each show in dataStore:          │
    │   synchronized(show) {               │
    │     for each showSeat:               │
    │       if LOCKED and timestamp        │
    │          + 10 min < now:             │
    │         set AVAILABLE                │
    │         clear timestamp              │
    │   }                                  │
    └──────────────────────────────────────┘
```

- **Monitor object:** The `Show` instance is the lock — every seat mutation on that show acquires the same monitor
- **Lock timeout:** 10 minutes (`LOCK_TIMEOUT_MINUTES = 10`), configurable
- **Cleanup interval:** Every 30 seconds, a single daemon thread scans all shows for expired locks
- **Deadlock prevention:** Only one monitor is ever held at a time (the Show). Seats are sorted by ID before mutation to ensure consistent ordering within the critical section
- **Visibility guarantee:** All status changes happen inside `synchronized` blocks, ensuring happens-before ordering across threads
- **Cancel safety:** `unlockSeats()` releases both LOCKED and BOOKED seats — this supports cancellation of confirmed bookings

---

## 5. Design Patterns

Four design patterns are employed in this system, each chosen to solve a specific extensibility or maintainability problem rather than for academic exercise. The Strategy pattern decouples pricing logic from show creation so that different events (surge, matinee, holiday) can apply different pricing rules without modifying the service layer. The Observer pattern decouples notification delivery from booking logic so that adding SMS, push notifications, or analytics tracking requires zero changes to BookingServiceImpl. The Builder pattern tames the complexity of constructing Show and Booking objects which each have 5-7 fields and would otherwise require error-prone telescoping constructors. The Singleton pattern provides a single point of access to the in-memory data store.

### Pattern Interaction

```
    ┌──────────────────────────────────────────────────┐
    │                BookingServiceImpl                 │
    │                                                  │
    │  ┌───────────────┐    ┌────────────────────────┐ │
    │  │ SeatLockMgr   │    │ List<BookingObserver>  │ │
    │  │ (concurrency) │    │  ├─ EmailNotification  │ │
    │  └───────────────┘    │  └─ SMSNotification    │ │
    │                       └────────────────────────┘ │
    └──────────────────────────────────────────────────┘
                     │
                     ▼  uses
    ┌──────────────────────────────────────────────────┐
    │              ShowServiceImpl                      │
    │                                                  │
    │  ┌──────────────────────────┐                    │
    │  │ PricingStrategy          │                    │
    │  │  ├─ StandardPricing      │                    │
    │  │  └─ SurgePricing         │                    │
    │  └──────────────────────────┘                    │
    │                                                  │
    │  Show.Builder ────► Show                         │
    │  Booking.Builder ──► Booking                     │
    └──────────────────────────────────────────────────┘
```

- **Strategy (PricingStrategy):** Open/Closed Principle — new pricing schemes (matinee, holiday, student discount) are added by implementing the `PricingStrategy` interface, not by modifying `ShowServiceImpl`
- **Observer (BookingObserver):** Single Responsibility — `BookingServiceImpl` handles booking logic; notification channels handle delivery. Adding a PushNotificationService requires zero changes to the booking code
- **Builder (Show.Builder, Booking.Builder):** Encapsulation — construction logic is isolated in the Builder; required field validation happens in `build()`, preventing partially constructed objects from leaking
- **Singleton (InMemoryDataStore):** Centralized access — all services share the same `ConcurrentHashMap`-backed store without passing references through constructors

---

## 6. State Machines

The system has two core state machines that govern the lifecycle of transactional entities: ShowSeat status and Booking status. These two machines are tightly coupled — a booking's confirmation triggers seat transitions, and a seat's expiry can invalidate a booking. The ShowSeat state machine is the more critical of the two because it is the one that prevents double-booking: only AVAILABLE seats can be locked, and only LOCKED seats can be booked. Any violation of these transitions results in an exception that fully rolls back the operation.

### SeatStatus Transitions

```
                  ┌───────────┐
           ┌──────│ AVAILABLE │◄──────────────┐
           │      └─────┬─────┘               │
           │            │                     │
           │        lockSeats()          unlockSeats()
           │            │               (cancel or expire)
           │            ▼                     │
           │      ┌───────────┐               │
           │      │  LOCKED   │───────────────┘
           │      └─────┬─────┘
           │            │
           │      confirmBooking()
           │            │
           │            ▼
           │      ┌───────────┐
           │      │  BOOKED   │
           └──────│           │
      cancelBooking()  └───────────┘
```

### BookingStatus Transitions

```
                  ┌───────────┐
                  │  PENDING  │
                  └──┬─────┬──┘
                     │     │
            confirmBooking() cancelBooking()
                     │     │
              ┌──────▼┐  ┌─▼────────┐
              │CONFIRM│  │CANCELLED │
              │  ED   │  │          │
              └───┬───┘  └──────────┘
                  │
           cancelBooking()
                  │
              ┌───▼──────┐
              │CANCELLED │
              └──────────┘
```

- **AVAILABLE → LOCKED:** Triggered by `SeatLockManager.lockSeats()`. Requires all selected seats to be AVAILABLE (all-or-nothing). Sets `lockTimestamp` to `now()`
- **LOCKED → AVAILABLE:** Triggered by cancellation (`unlockSeats()`), lock expiry (daemon thread), or payment failure. Clears `lockTimestamp`
- **LOCKED → BOOKED:** Triggered by `BookingServiceImpl.confirmBooking()`. Only occurs after successful payment
- **BOOKED → AVAILABLE:** Triggered by `cancelBooking()` on a confirmed booking. Releases seats back to the pool
- **PENDING → CONFIRMED:** Only valid transition for confirmation. Guard: `status != PENDING` throws `IllegalStateException`
- **PENDING → CANCELLED:** User abandons or payment fails
- **CONFIRMED → CANCELLED:** User requests cancellation of a confirmed booking; seats are released, refund is processed
- **Invalid:** CANCELLED → any state, AVAILABLE → BOOKED (must go through LOCKED first)

---

## 7. Error Handling

The system uses a custom exception hierarchy rooted in `RuntimeException` to signal business-logic violations without polluting method signatures with checked exceptions. Each exception type maps to a specific domain failure: a seat that's no longer available, a booking that can't be found, or a payment that didn't go through. The service layer catches and propagates these exceptions cleanly — when a `SeatNotAvailableException` is thrown inside `lockSeats()`, no seats are locked (the all-or-nothing check happens before any mutation), so there is no inconsistent state to roll back.

### Error Propagation

```
    User Action
         │
         ▼
    ┌────────────┐
    │  Service   │
    │  Layer     │
    └──┬─────┬───┘
       │     │
   success   failure
       │     │
       │     ▼
       │  ┌──────────────────────────────────┐
       │  │ SeatNotAvailableException         │ ← seat already LOCKED/BOOKED
       │  │ IllegalArgumentException          │ ← null/empty seats, past show
       │  │ IllegalStateException             │ ← invalid state transition
       │  │ BookingNotFoundException          │ ← booking ID not in store
       │  │ PaymentFailedException            │ ← payment gateway rejected
       │  └──────────────────────────────────┘
       │                    │
       │            rollback (if needed)
       │                    │
       ▼                    ▼
    ┌────────┐      ┌──────────────┐
    │ Return │      │ Unlock seats │
    │ result │      │ Update status│
    └────────┘      └──────────────┘
```

- **`SeatNotAvailableException`** — thrown when any seat in the selection is not AVAILABLE. No partial locking occurs; the check runs before any mutation
- **`IllegalArgumentException`** — thrown for invalid input: null/empty seat list, or attempting to book a show whose start time is in the past
- **`IllegalStateException`** — thrown for invalid state transitions: confirming a non-PENDING booking, double-cancelling, or building a Show/Booking with missing required fields
- **`BookingNotFoundException`** — thrown when a booking ID is not found in the data store (reserved for future lookup operations)
- **`PaymentFailedException`** — thrown when the payment gateway rejects a transaction (currently simulated as always-success)
- All custom exceptions extend `RuntimeException` and include `serialVersionUID` for clean compilation with `-Xlint:all`
- The service layer never catches and swallows exceptions — they propagate to the caller (Main.java or test harness) for handling

---

## 8. Trade-offs

Every design document should be honest about what was deliberately left out and why. The following features are out of scope for this LLD implementation, not because they're unimportant, but because including them would shift the focus away from the core design principles being demonstrated. Each omission is a conscious decision with a clear rationale.

- **No database / persistence:** All data lives in `ConcurrentHashMap` and is lost on process restart. This keeps the focus on OOP design rather than JDBC or ORM plumbing. In production, the data store would be replaced with repositories backed by PostgreSQL or similar
- **No REST API layer:** There is no HTTP server, no controllers, no JSON serialization. The system is exercised through `Main.java`. In production, Spring Boot or a similar framework would expose RESTful endpoints
- **No real payment gateway:** `PaymentServiceImpl` always returns COMPLETED after a 500ms simulated delay. In production, this would integrate with Razorpay, Stripe, or a similar SDK
- **No user authentication:** Users are plain POJOs with no password, session, or JWT. The system trusts the caller identity
- **No screen overlap validation:** `ShowServiceImpl.createShow()` does not check whether another show is already scheduled on the same screen at an overlapping time. In production, this would be a required validation
- **No request queuing within a car:** Each booking operation is synchronous and blocking. In production, a message queue (Kafka, RabbitMQ) would decouple request intake from processing
- **No sophisticated seat selection UI:** There is no concept of a seat map, adjacency preference, or "best available" algorithm. Users select seats by reference
- **Simplified lock expiry:** The daemon runs on a fixed 30-second schedule. In production, a more precise per-booking timer (using `ScheduledFuture` per lock) would avoid the worst-case 30s delay between actual expiry and cleanup
- **Single-JVM limitation:** The `synchronized` keyword only works within a single JVM. In a distributed deployment, distributed locks (Redis / ZooKeeper) would replace the monitor-based approach
- **No event sourcing or audit trail:** State changes are applied directly to objects. In production, an event log would track every transition for debugging and compliance

---

