# LLD Projects — BookMyShow & Elevator System

Two independent Low-Level Design implementations built in pure Java with zero external dependencies.

---

## Projects

### 1. BookMyShow — Movie Ticket Booking System

A concurrent ticket booking system demonstrating seat locking, payment processing, and notification delivery.

**Key Concepts:**
- Thread-safe seat locking with `synchronized` + background expiry daemon
- Strategy pattern for pluggable pricing (Standard, Surge)
- Observer pattern for booking notifications (Email, SMS)
- Builder pattern for complex object construction (Show, Booking)
- All-or-nothing atomic seat locking with deadlock prevention

**Design Patterns:** Strategy, Observer, Builder, Singleton

### 2. Elevator System — Multi-Elevator Dispatch

A multi-car elevator dispatch system demonstrating pluggable scheduling algorithms and emergency handling.

**Key Concepts:**
- Abstract `ElevatorCar` with concrete `StandardElevatorCar` for extensibility
- Strategy pattern for swappable dispatch algorithms (FCFS, Optimised/Nearest)
- Template Method pattern in the Button hierarchy (`press()` → `onPress()`)
- Singleton `ElevatorSystem` for global emergency access
- Emergency event propagation across all cars

**Design Patterns:** Strategy, Template Method, Observer (simplified), Singleton

---

## How to Compile and Run

### BookMyShow

```bash
cd BookMyShow/src
javac -encoding UTF-8 -d ../out enums/*.java models/*.java exceptions/*.java services/interfaces/*.java services/impl/*.java concurrency/*.java Main.java
java -cp ../out Main
```

### Elevator System

```bash
cd Elevator/src
javac -encoding UTF-8 -d ../out com/elevator/enums/*.java com/elevator/model/*.java com/elevator/exception/*.java com/elevator/button/*.java com/elevator/panel/*.java com/elevator/emergency/*.java com/elevator/car/*.java com/elevator/strategy/*.java com/elevator/ElevatorSystem.java com/elevator/Main.java
java -cp ../out com.elevator.Main
```

---

## Project Structure

```
BookMYelevator/
├── BookMyShow/
│   ├── src/
│   │   ├── enums/              SeatType, SeatStatus, BookingStatus, PaymentStatus
│   │   ├── models/             User, Movie, Seat, Screen, Cinema, City, Show, ShowSeat, Booking, Payment
│   │   ├── exceptions/         SeatNotAvailableException, BookingNotFoundException, PaymentFailedException
│   │   ├── services/
│   │   │   ├── interfaces/     SearchService, ShowService, BookingService, PaymentService, PricingStrategy, BookingObserver
│   │   │   └── impl/          Implementations + InMemoryDataStore (Singleton)
│   │   ├── concurrency/        SeatLockManager (synchronized + ScheduledExecutorService)
│   │   └── Main.java           Demo driver
│   └── DESIGN.md               Paragraph → Flowchart → Bullets format
│
├── Elevator/
│   ├── src/
│   │   └── com/elevator/
│   │       ├── enums/           Direction, ElevatorStatus, RequestType
│   │       ├── model/           Request, Door
│   │       ├── exception/       ElevatorException, InvalidFloorException, NoCarAvailableException
│   │       ├── button/          Button (abstract), Up, Down, Floor, Alarm, Open, Close
│   │       ├── panel/           OutsidePanel, InsidePanel
│   │       ├── emergency/       EmergencyEvent, EmergencyHandler, EmergencyEventListener, BasicEmergencyHandler
│   │       ├── car/             ElevatorCar (abstract), StandardElevatorCar
│   │       ├── strategy/        ElevatorStrategy (interface), FCFSStrategy, OptimisedStrategy
│   │       ├── ElevatorSystem.java   Orchestrator (Singleton)
│   │       └── Main.java             Demo driver
│   └── DESIGN.md
│
└── README.md                   (this file)
```

---

## Tech Stack

- **Language:** Java 17+
- **Build:** Raw `javac` / `java` — no Maven, no Gradle, no frameworks
- **Storage:** In-memory (`ConcurrentHashMap` for BookMyShow, `ArrayList` for Elevator)
- **Dependencies:** None

---

## Detailed Design

Each project has a `DESIGN.md` file following the **paragraph → flowchart → bullets** format:
- `BookMyShow/DESIGN.md` — 8 sections covering system overview, domain model, booking flow, concurrency, patterns, state machines, error handling, trade-offs
- `Elevator/DESIGN.md` — 8 sections covering system overview, domain model, request flow, dispatch strategies, emergency flow, state machine, button hierarchy, trade-offs
