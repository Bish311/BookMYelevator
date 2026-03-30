# Elevator System — Design Document

---

## 1. System Overview

The Elevator System is a multi-car dispatch simulator that models an elevator bank in a building with N floors and M elevator cars. Users interact with the system through two types of panels: outside panels on each floor (with UP and DOWN buttons) and inside panels within each car (with floor buttons, an alarm, and door controls). When a user presses a button, the system creates a request, passes it to the active dispatch strategy, which selects the best available car, and that car moves to the target floor. The system also handles emergencies — when an alarm is triggered from any car, all elevators in the building stop immediately, open their doors, and fire registered emergency handlers.

### Architecture

```
    ┌──────────────────────────────────────────────────────────────┐
    │                     ElevatorSystem                           │
    │                  (Singleton Orchestrator)                     │
    └──────┬────────────────┬──────────────────┬──────────────────┘
           │                │                  │
    ┌──────▼──────┐  ┌──────▼──────────┐  ┌───▼───────────────┐
    │ OutsidePanel│  │  ElevatorCar    │  │ ElevatorStrategy  │
    │ (per floor) │  │  (abstract)     │  │ (interface)       │
    │             │  │                 │  │                   │
    │ UpButton    │  │ InsidePanel     │  │ FCFSStrategy      │
    │ DownButton  │  │ Door            │  │ OptimisedStrategy │
    └─────────────┘  │ EmergencyHandlers  └───────────────────┘
                     └──────┬──────────┘
                            │
                     ┌──────▼──────────────┐
                     │ StandardElevatorCar  │
                     │ (concrete)           │
                     └─────────────────────┘

    Request ─── simple data holder (floor, direction, type)
    EmergencyEvent ─── simple data holder (description, timestamp)
```

- **Language:** Java 17+ (imperative style only — no streams, no lambdas, no comments in source)
- **Storage:** In-memory `ArrayList` collections — no database, no persistence
- **Concurrency:** Single-threaded simulation — all requests handled sequentially
- **External Dependencies:** None — compile with `javac`, run with `java`
- **Assumptions:** Single JVM, synchronous request handling, no real-time delays

---

## 2. Domain Model

The domain model is organized into two conceptual layers: the structural layer and the behavioral layer. The structural layer contains entities that represent the physical building infrastructure — floors, panels, buttons, doors, and the elevator cars themselves. The behavioral layer contains the dispatch strategy, emergency event system, and the orchestrator that wires everything together. A key architectural decision is that `ElevatorCar` is abstract, with `StandardElevatorCar` as the concrete implementation, because real-world buildings have different car types (freight, express, service) that skip certain floors or have different weight limits. This abstraction point allows future car types to be added without modifying any existing code.

### Class Hierarchy

```
    ElevatorSystem (Singleton)
     ├──* OutsidePanel (one per floor)
     │     ├── UpButton
     │     └── DownButton
     │
     ├──* ElevatorCar (abstract)
     │     │
     │     └── StandardElevatorCar (concrete)
     │           ├── InsidePanel
     │           │     ├──* FloorButton (one per floor)
     │           │     ├── AlarmButton
     │           │     ├── OpenButton
     │           │     └── CloseButton
     │           ├── Door
     │           └──* EmergencyHandler
     │
     └── ElevatorStrategy (interface)
           ├── FCFSStrategy
           └── OptimisedStrategy

    Button (abstract)
     ├── UpButton
     ├── DownButton
     ├── FloorButton
     ├── AlarmButton
     ├── OpenButton
     └── CloseButton

    Legend:
      ──*   one-to-many composition
      ──    single composition
```

- **Abstract classes:** `ElevatorCar` (extensible for freight/express/service cars) and `Button` (Template Method for press behavior)
- **Immutable entities:** `Request` (final fields, no setters), `EmergencyEvent` (final fields, auto-generated timestamp)
- **Mutable entities:** `Door` (isOpen), `ElevatorCar` (currentFloor, status), `Button` (isPressed)
- **Interfaces:** `ElevatorStrategy` (dispatch algorithm), `EmergencyHandler` (event handling), `EmergencyEventListener` (event subscription)
- **Singleton:** `ElevatorSystem` — used reluctantly, only because `AlarmButton` needs global access to trigger system-wide emergency

---

## 3. Request Flow

The request flow begins when a user interacts with a button panel, either on a floor (outside request) or inside an elevator car (inside request). The panel creates a Request object — a simple data holder carrying the floor number, direction, and request type. The ElevatorSystem receives this request and passes it to the active dispatch strategy, which selects the best available car. The selected car then moves to the target floor, automatically closing its door if it was open, opens its doors upon arrival, and returns to a stationary state. If no car is available for dispatch, a NoCarAvailableException is thrown and no car moves.

### Flow

```
    Button pressed
         │
         ▼
    ┌────────────┐     ┌─────────────────┐
    │   Panel    │────►│  Create Request  │
    └────────────┘     └────────┬────────┘
                                │
                       ┌────────▼────────┐
                       │  ElevatorSystem │
                       │  dispatch()     │
                       └────────┬────────┘
                                │
                       ┌────────▼────────┐     ┌──────────────────┐
                       │   Strategy      │     │  No car? THROW   │
                       │   selects car   │────►│  NoCarAvailable  │
                       └────────┬────────┘     └──────────────────┘
                                │
                       ┌────────▼────────┐
                       │  Door open?     │
                       │  Close it first │
                       └────────┬────────┘
                                │
                       ┌────────▼────────┐
                       │  Car moves      │
                       │  to floor       │
                       └────────┬────────┘
                                │
                       ┌────────▼────────┐
                       │  Doors open     │
                       │  Status: STAT.  │
                       └─────────────────┘
```

- Outside requests come from floor panels and include a direction (UP or DOWN); inside requests come from car panels and specify a target floor
- The strategy decides which car handles the request — this is pluggable and can be swapped at runtime via `setStrategy()`
- If no car is available (all moving or under maintenance), a `NoCarAvailableException` is thrown
- The car automatically closes its door before moving if it was left open from a previous stop
- If the car is under maintenance (`UNDER_MAINTENANCE`), it prints a message and refuses to move
- An invalid floor number (below 1 or above totalFloors) throws `InvalidFloorException`

---

## 4. Dispatch Strategies

The dispatch algorithm is the most likely component to change in an elevator system — different buildings, traffic patterns, and peak hours call for different scheduling approaches. By separating the algorithm behind the `ElevatorStrategy` interface, we can swap between strategies at runtime without modifying `ElevatorSystem` or any other class. This is a textbook application of the Strategy pattern and directly satisfies the Open/Closed Principle. Currently two strategies are implemented: FCFS (simple and fair) and Optimised (smarter, less travel time).

### Decision Flow

```
    Request arrives at Strategy
              │
              ▼
    ┌─────────────────────────────────────────────┐
    │              FCFSStrategy                    │
    │                                              │
    │  for each car:                               │
    │    if car.status == STATIONARY:               │
    │      return car        ◄── first match wins  │
    │                                              │
    │  no match → throw NoCarAvailableException    │
    └──────────────────────────────────────────────┘

    ┌─────────────────────────────────────────────┐
    │           OptimisedStrategy                  │
    │                                              │
    │  Pass 1: Find nearest STATIONARY car         │
    │    track smallest |car.floor - req.floor|    │
    │    return best match                         │
    │                                              │
    │  Pass 2 (fallback): If no STATIONARY car,    │
    │    pick any car NOT UNDER_MAINTENANCE         │
    │                                              │
    │  Still nothing → throw NoCarAvailableException│
    └──────────────────────────────────────────────┘
```

- **FCFSStrategy:** Picks the first stationary car in the list. Simple and predictable. `shouldStopAt()` always returns false (FCFS does not interrupt journeys)
- **OptimisedStrategy:** Picks the nearest stationary car by absolute distance. Falls back to any non-maintenance car if none are stationary. Tracks car destinations in a `Map<ElevatorCar, Integer>` for mid-journey stop decisions
- **Adding a new strategy:** Implement `ElevatorStrategy`, provide `dispatch()` and `shouldStopAt()`, pass it to `ElevatorSystem.setStrategy()`. Zero changes to existing code
- **Runtime swap:** Call `system.setStrategy(new MyNewStrategy())` at any point — the next dispatch will use the new algorithm

---

## 5. Emergency Flow

The emergency system is designed around a simplified Observer pattern. When a user presses the alarm button inside any elevator car, the `AlarmButton.onPress()` method reaches the `ElevatorSystem` singleton and calls `triggerEmergency()`. The system then iterates through every car in the building and calls `onEmergency()` on each one. Each car responds by immediately setting its status to STATIONARY, opening its doors, and delegating to its registered `EmergencyHandler` objects. The `BasicEmergencyHandler` is the default handler registered on every car during system initialization.

### Flow

```
    AlarmButton.onPress()
         │
         ▼
    ┌──────────────────────────────┐
    │ ElevatorSystem.getInstance() │
    │ .triggerEmergency(event)     │
    └──────────────┬───────────────┘
                   │
         ┌─────────▼─────────┐
         │ for each car:     │
         │   car.onEmergency │
         └─────────┬─────────┘
                   │
    ┌──────────────▼──────────────┐
    │  ElevatorCar.onEmergency()  │
    │                             │
    │  1. status = STATIONARY     │
    │  2. print emergency message │
    │  3. door.open()             │
    │  4. for each handler:       │
    │       if canHandle() →      │
    │         handler.handle()    │
    └─────────────────────────────┘
```

- The alarm button reaches the system via `ElevatorSystem.getInstance()` — this is why the system is a singleton
- **ALL** cars stop, regardless of their current state (moving, stationary, or even mid-transit)
- Doors open on every car to allow passengers to exit safely
- `BasicEmergencyHandler.canHandle()` returns true for all events; custom handlers can filter by event description or type
- Emergency handlers are registered on each car via `registerHandler()` — the system registers a `BasicEmergencyHandler` on every car during initialization
- After an emergency, all cars are STATIONARY with doors open — normal operation can resume by issuing new requests

---

## 6. State Machine

The elevator car has four possible states that govern its behavior and determine which operations are valid. The STATIONARY state is the resting state — a car can only be dispatched when it is STATIONARY. The MOVING_UP and MOVING_DOWN states are transient and exist only during the simulated movement between floors. The UNDER_MAINTENANCE state is a special lockout state where the car refuses all move commands and is excluded from dispatch. In the current single-threaded simulation, the MOVING states are set and immediately cleared within the `moveToFloor()` method, but in a real concurrent implementation they would persist for the duration of actual movement.

### State Transitions

```
                ┌───────────────┐
         ┌──────│  STATIONARY   │◄──────────────┐
         │      └──┬─────────┬──┘               │
         │         │         │                  │
    maintenance  move UP   move DOWN         arrived
         │         │         │                  │
         ▼         ▼         ▼                  │
  ┌──────────────┐ ┌──────────┐  ┌─────────────┘
  │    UNDER_    │ │MOVING_UP │  │ MOVING_DOWN │
  │ MAINTENANCE  │ └──────────┘  └─────────────┘
  └──────────────┘

         ── On Emergency ──
         Any state ──► STATIONARY
```

- **STATIONARY → MOVING_UP:** Car starts moving to a higher floor (target > current)
- **STATIONARY → MOVING_DOWN:** Car starts moving to a lower floor (target < current)
- **STATIONARY → UNDER_MAINTENANCE:** Car is taken out of service via `setStatus(UNDER_MAINTENANCE)`
- **MOVING_UP → STATIONARY:** Car arrives at target floor
- **MOVING_DOWN → STATIONARY:** Car arrives at target floor
- **Any state → STATIONARY:** Emergency event forces immediate stop
- **UNDER_MAINTENANCE → (blocked):** Car in maintenance refuses `moveToFloor()` and prints a message. Must be manually restored to STATIONARY
- **Invalid:** Direct transition from MOVING_UP to MOVING_DOWN (must pass through STATIONARY)

---

## 7. Button Hierarchy

The Button class hierarchy uses the Template Method pattern. The abstract `Button` class defines the `press()` method which sets the `isPressed` flag and then delegates to the abstract `onPress()` method. Each concrete button subclass implements `onPress()` with its own specific behavior — printing a message, creating a request, or triggering an emergency. This design ensures all buttons share the same press/reset lifecycle while allowing each button type to define its own response to being pressed.

### Class Tree

```
    Button (abstract)
     │
     │  press() {
     │    isPressed = true;
     │    onPress();        ◄── Template Method
     │  }
     │
     │  reset() {
     │    isPressed = false;
     │  }
     │
     │  abstract onPress();
     │
     ├── UpButton(floor)
     │     └── onPress(): "Up button pressed on floor [floor]."
     │
     ├── DownButton(floor)
     │     └── onPress(): "Down button pressed on floor [floor]."
     │
     ├── FloorButton(targetFloor)
     │     └── onPress(): "Floor [targetFloor] button pressed inside elevator."
     │
     ├── AlarmButton()
     │     └── onPress(): "ALARM triggered!" + ElevatorSystem.getInstance().triggerEmergency(event)
     │
     ├── OpenButton()
     │     └── onPress(): "Open button pressed."
     │
     └── CloseButton()
           └── onPress(): "Close button pressed."
```

- **Template Method:** `press()` is final behavior — set flag, call `onPress()`. Each subclass only defines the `onPress()` hook
- **UpButton / DownButton:** Carry a `floor` field representing the floor they are installed on. Located on `OutsidePanel`
- **FloorButton:** Carries a `targetFloor` field. One instance per floor inside each car's `InsidePanel`
- **AlarmButton:** The only button that reaches outside its own hierarchy — it calls `ElevatorSystem.getInstance()` to trigger a system-wide emergency
- **OpenButton / CloseButton:** Cosmetic buttons that print a message. In a real implementation, they would control the car's door

---

## 8. Trade-offs

Every design document should be honest about what was deliberately left out and why. The following features are out of scope for this LLD implementation, not because they are unimportant, but because including them would shift the focus away from the core design principles being demonstrated.

- **No real-time simulation:** Movement is instantaneous — `moveToFloor()` sets the current floor immediately. In production, each car would be its own thread with actual delays between floors
- **No concurrency:** The entire simulation is single-threaded. In production, each car would run on its own thread with a shared `BlockingQueue` for requests and `synchronized` blocks on car state
- **No request queuing:** Each request is handled immediately and completely. There is no internal queue within a car for batching multiple floor stops into an optimized route
- **No SCAN/LOOK algorithms:** Only FCFS and nearest-car are implemented. Sophisticated scheduling algorithms (SCAN, C-SCAN, LOOK) are discussed in interviews but not implemented here
- **No weight tracking:** Cars have a `weightLimit` field but do not track current weight or refuse overweight passengers
- **No door sensors:** Doors open and close instantly. There is no obstruction detection, no hold-open timer, and no safety mechanism
- **No floor display panels:** There are no indicators showing current floor or direction on the outside of the car
- **No VIP/express/freight cars:** Only `StandardElevatorCar` exists. Express cars that skip floors, freight elevators with different speed limits, and VIP elevators with restricted access would require additional `ElevatorCar` subclasses
- **Simplified `shouldStopAt()`:** The `OptimisedStrategy.shouldStopAt()` method is a basic implementation. A real system would use a priority queue of pending stops per car
- **Singleton trade-off:** `ElevatorSystem` is a singleton purely because `AlarmButton` needs global access. In production, dependency injection would eliminate this coupling
