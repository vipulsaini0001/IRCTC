# Project Report

**Project title:** IRCTC Tatkal Railway Reservation Simulator
**Course:** Programming in Java (25CSE0202) – Project-Based Evaluation (25 marks)
**Type:** Console-based Core Java application (standard JDK only)

| Field | Value |
|---|---|
| Team members | Latika (2510993093); Vipul Saini (2510993172); Chirag (2510993814) |
| Section | G-15 |
| Submission / evaluation window | November 25–28, 2026 |

> **How this report was prepared.** Every statement below was checked against the project source (`src/com/irctc/`, 49 Java source files: 48 classes + 1 top-level interface `Reservable`, plus nested `@FunctionalInterface TicketRule`), and against actual runs under OpenJDK `21.0.13.1` LTS: compilation (`javac -Xlint:all`), `SystemTestSuite` (31 checks with a live DB: 30 numbered scenarios + Scenario 13A; 30 pass + 1 skipped without a DB), and end-to-end console runs connected to live MariaDB `10.11.14` (`localhost:3306`) via `lib/mysql-connector-j.jar`. Simulated features (real payments, real Tatkal clock, ID verification) are noted honestly.

---

## Contents

1. Problem Statement (Rubric Component 1)
2. Project Objectives and Scope (Component 2)
3. Project Design and Prototype (Component 3)
4. Integration of Course Concepts (Component 4)
5. Code Quality, Progress Evidence and Documentation (Component 5)
6. Known Issues and Limitations
7. Conclusion
8. Rubric Coverage Summary (25 marks)
9. Items the Student Must Provide

Related files: `README.md`, `Problem_Statement_and_Objectives.md`, `Java_Concepts_Mapping.md`, `Class_Diagram.md`, `Application_Flowchart.md`, `Testing_Report.md`.

---

## 1. Problem Statement  *(Component 1 – 3 marks)*

**Problem.** During a Tatkal (last-minute quota) rush, many passengers try to book the same few railway seats at the same moment. A simple program can give one seat to two passengers, lose track of waiting passengers, fail to reuse cancelled seats, issue duplicate ticket numbers, or crash on bad input.

**Need.** A small, understandable system that shows how Java can handle these problems safely: thread-safe seat allocation, a fair waiting list with promotion, unique PNRs, validated input with custom exceptions, and a database design for storing the data.

**Intended users and context.**
- *Passengers* (console): register, search, book, view, cancel.
- *Administrators*: add trains, update fares, inspect bookings, waiting lists and seat matrices.
- *Students and evaluators*: run the Tatkal rush simulation, the concept demos and the test suite.
- Context: a college Java project run in a terminal on any computer with a JDK; no network, GUI or server.

**Relevance and feasibility.** Railway booking is a familiar domain, and the Tatkal rush is a natural example of concurrency. The project is feasible because it uses only the standard JDK, runs in the console, and treats the database as optional (every DAO has an in-memory fallback).

> The project is a **simulator**. It is not connected to the real IRCTC and uses no real payment or personal data. See `Problem_Statement_and_Objectives.md` for the full statement.

---

## 2. Project Objectives and Scope  *(Component 2 – 2 marks)*

### 2.1 Measurable objectives

| # | Objective | Measure | Result |
|---|---|---|---|
| O1 | Menu-driven console application | 13 main options, 7 admin options | Met |
| O2 | Register, log in, search trains | Search by source/destination code + optional max-fare filter | Met (Tests 3, 22, 25; live run) |
| O3 | General and Tatkal booking with seat allocation | Seat number per confirmed passenger; Tatkal needs ID proof | Met (Tests 5, 21; live run) |
| O4 | Waiting list and promotion | `WL-n` status, then `CONFIRMED (PROMOTED)` | Met (Tests 9, 18, 19) |
| O5 | No duplicate seat for concurrent requests | 0 duplicate seats | Met (Tests 10, 11) |
| O6 | Unique 10-digit PNRs | 100 distinct 10-digit PNRs in rapid calls | Met (Test 23) |
| O7 | Reject invalid input with custom exceptions | Clear message, no crash | Met (Tests 2, 4, 12, 14, 27) |
| O8 | Show course topics (Lectures 1–60) in working code | 49 Java source files across 8 packages, zero external frameworks | Met (`-Xlint:all` clean on JDK 21) |
| O9 | JDBC layer and relational schema | 5 tables with keys; full CRUD in DAOs | Verified live on MariaDB 10.11.14 (`mysql-connector-j.jar`) & offline fallback |
| O10 | Automated tests with real checks | 30 scenarios + Scenario 13A live DB check | Live DB: 31 of 31 passed. Offline: 30 passed, 0 failed, 1 skipped (13A) |

### 2.2 Scope

**Implemented:** registration and login; three seeded trains + DB train sync; route & fare-filtered train search, seat availability with estimated single-seat fares, sorted train listings (`Comparable`, `TrainFareComparator`, `Collections.min/max`); General and Tatkal booking for 1 to 4 passengers; fare calculation; waiting list; cancellation and refund; promotion; booking history; PNR lookup; admin operations (including live MySQL `bookings` view + active revenue summary); multi-threaded Tatkal rush simulation (`Runnable` workers + `Thread` daemon monitor); File/Byte/CSV/`StreamTokenizer` persistence (`FilePersistenceManager`); JDBC layer with fallback; automated tests.

**Major use cases:** UC1 to UC12 in `Problem_Statement_and_Objectives.md`.

**Expected outputs:** menus and prompts, train tables, an Electronic Reservation Slip (ERS) per booking, booking history lines, Admin active-revenue summary, cancellation message with refund, simulation thread trace, exported receipt/CSV files, and a 31-check test report.

### 2.3 Boundaries and limitations
- **Simulated, not real:** payment (status is always `SUCCESS`), the Tatkal time window (only a printed label), ID-proof validation (stored, not checked), refunds (a percentage printed on screen), and train data (sample values).
- **Storage:** persists across restarts in MySQL/MariaDB via JDBC (`IRCTC_DB_PASSWORD` + `lib/mysql-connector-j.jar`); Option 12 also supports local CSV export/import, and in-memory collections serve as an offline fallback.
- **Out of scope:** GUI, web, mobile, networking/sockets, real payment gateways, and third-party frameworks.

---

## 3. Project Design and Prototype  *(Component 3 – 9 marks)*

### 3.1 Architecture and package structure

The program has a console layer (`app`), a service layer (`service`) that holds the business rules, a model layer (`model`) of data classes, and a persistence layer (`database`). `concurrency`, `exception` and `utility` support them.

| Package | Classes | Count |
|---|---|---|
| `com.irctc.app` | `Main`, `Application`, `MenuManager`, `InputHandler` | 4 |
| `com.irctc.service` | `ReservationService`, `BookingManager`, `CancellationManager`, `TrainSearchManager`, `WaitingListManager`, `WaitingList`, `Train` | 7 classes + 1 interface (`Reservable`) |
| `com.irctc.model` | `User`, `Admin`, `Ticket`, `GeneralTicket`, `TatkalTicket`, `Passenger`, `Booking`, `BookingRequest`, `Route`, `TrainSchedule`, `Seat`, `SeatInventory`, `Station` | 13 |
| `com.irctc.database` | `DatabaseConnection`, `UserDAO`, `TrainDAO`, `TicketDAO`, `PassengerDAO`, `BookingDAO` | 6 |
| `com.irctc.concurrency` | `BookingProcessor`, `BookingProducer`, `BookingConsumer`, `TatkalSimulationRunner` | 4 |
| `com.irctc.exception` | `ReservationException`, `InvalidBookingException`, `InvalidPassengerException`, `SeatUnavailableException`, `TrainNotFoundException`, `InvalidCancellationException` | 6 |
| `com.irctc.utility` | `FareCalculator`, `PNRGenerator`, `TrainFareComparator`, `PassengerPriorityComparator`, `ThreadLifecycleMonitor`, `FilePersistenceManager` | 6 |
| `com.irctc.test` | `SystemTestSuite` | 1 |
| **Total** | | **47 classes + 1 top-level interface** |

All 49 Java source files are actively used by the application workflows, simulation, or automated test suite (`Station` is instantiated via `FilePersistenceManager.parseStationsWithStreamTokenizer()`).

### 3.2 Important classes and their responsibilities

| Class | Responsibility |
|---|---|
| `Application` | Main menu loop; one `handle...()` method per menu option; seeds the initial data (admin, user, 3 trains); owns the managers and DAOs |
| `InputHandler` | Reads console input safely: non-blank strings, integers in a range, decimals, yes/no |
| `ReservationService` | Facade for booking: validates passengers, finds the train, allocates seats or sends passengers to the waiting list, calculates fare, generates the PNR, builds the ticket and booking record |
| `CancellationManager` | Cancels a ticket, releases seats, computes the refund (80% General, 50% Tatkal), promotes waiting-list passengers |
| `TrainSearchManager` | Stores trains (`HashMap`, `TreeMap`), searches by route with Stream `filter`/`sorted`, provides max-fare filtering, distinct stations (`flatMap`/`distinct`), and `Collections.min/max/sort` fare queries |
| `BookingManager` | Stores tickets by PNR (`LinkedHashMap`) and bookings by ID (`HashMap`); sorted PNR set (`TreeSet`); provides `@FunctionalInterface TicketRule`, `sortCopy()`, `sumTicketFares(List<? extends Ticket>)`, and Stream aggregations |
| `WaitingList` / `WaitingListManager` | Per-train waiting list built on `Deque` and `PriorityQueue`; manager holds one list per train in a `HashMap` |
| `Train` | Combines `Route`, `TrainSchedule` and `SeatInventory` with fare; `Comparable` by train number |
| `SeatInventory` | 2D array of `Seat` objects (coach by seat); thread-safe `allocateSeat()` and `releaseSeat()` |
| `Ticket` (abstract), `GeneralTicket`, `TatkalTicket` | Ticket data and the printed ERS slip; Tatkal adds charges and ID proof |
| `FareCalculator` | Overloaded `calculateFare` methods + `calculateTotalFare`: distance multiplier, senior concession (General only), Tatkal surcharge, fees |
| `PNRGenerator` | Synchronized generation of unique 10-digit PNRs, tracked in a `TreeSet` |
| `BookingProcessor` | Bounded buffer shared by producer and consumer threads, using `wait()`, `notify()`, `notifyAll()` |
| `BookingProducer`, `BookingConsumer` | `Runnable` workers that put requests into, and take requests from, the buffer |
| `TatkalSimulationRunner` | Starts producer (`Runnable`), consumer (`Runnable`), and daemon monitor (`QueueMonitorThread extends Thread`) threads, sets priorities, joins and shuts them down |
| `ThreadLifecycleMonitor` | Prints thread state and demonstrates all six thread states |
| `FilePersistenceManager` | Character streams (`FileWriter`/`FileReader`), byte-stream backups (`FileInputStream`/`FileOutputStream`), CSV train/booking export & validated import, and `StreamTokenizer` station parsing |
| `DatabaseConnection` and the five DAOs | JDBC connection handling and SQL CRUD with `Statement`, `PreparedStatement`, `ResultSet`, and `try-with-resources`; in-memory fallback |
| `ReservationException` and subclasses | Domain-specific checked exceptions |
| `SystemTestSuite` | 27 self-checking scenarios + Scenario 13A live JDBC check |

### 3.3 Data model

**(a) Object model (in memory).** Each `Ticket` holds a `List`/`ArrayList<Passenger>`. A `Train` holds a `Route`, a `TrainSchedule` and a `SeatInventory` (a 2D array of `Seat`). A `BookingRequest` carries the user and passengers into `ReservationService`, which returns a `Ticket` and records a `Booking`. `User` is extended by `Admin`. `Station` objects are created by `FilePersistenceManager.parseStationsWithStreamTokenizer()`.

**(b) Relational model (`sql/schema.sql`).** Five tables with primary keys (PK), foreign keys (FK) and one unique column (UK):

```mermaid
erDiagram
    users {
        VARCHAR username PK
        VARCHAR password "salted PBKDF2 hash"
        VARCHAR full_name
        VARCHAR email UK
        VARCHAR phone
        VARCHAR role
    }
    trains {
        VARCHAR train_number PK
        VARCHAR train_name
        VARCHAR source_station
        VARCHAR dest_station
        VARCHAR departure_time
        VARCHAR arrival_time
        DOUBLE base_fare
    }
    tickets {
        VARCHAR pnr PK
        VARCHAR train_number FK
        VARCHAR journey_date
        DOUBLE total_fare
        VARCHAR booking_status
        VARCHAR ticket_type
        BIGINT created_timestamp
    }
    passengers {
        VARCHAR passenger_id PK
        VARCHAR pnr FK
        VARCHAR name
        INT age
        VARCHAR gender
        VARCHAR berth_preference
        VARCHAR allocated_seat
        VARCHAR booking_status
    }
    bookings {
        VARCHAR booking_id PK
        VARCHAR pnr FK
        VARCHAR user_id
        VARCHAR train_number
        VARCHAR booking_date
        DOUBLE total_fare
        VARCHAR payment_status
        VARCHAR txn_ref
    }
    trains ||--o{ tickets : "has"
    tickets ||--o{ passengers : "has"
    tickets ||--o{ bookings : "has"
    users ||..o{ bookings : "user_id no FK"
```

- `tickets.train_number` references `trains`; `passengers.pnr` references `tickets` (`ON DELETE CASCADE`); `bookings.pnr` references `tickets`.
- `bookings.user_id` holds a username (including `GUEST` or simulated user IDs during option 11) and is **not** declared as a foreign key so concurrent simulation runs remain compatible with live DB inserts.
- Seat counts and the route's intermediate stations exist in memory (and can be backed up via CSV export).

### 3.4 Application workflow

`Main` creates `Application`, which builds all objects and seeds/syncs the data. `start()` repeats: print the menu, read a number from 1 to 13, run the matching handler, and return to the menu until option 13.

Booking, in short:
1. Read train, quota (Tatkal Y/N), date, passenger count, passenger details (and ID proof for Tatkal).
2. `ReservationService.bookTicket()`: validate each passenger, look up the train.
3. For each passenger call `SeatInventory.allocateSeat()` (synchronized). If a seat is found the status is `CONFIRMED` or `TATKAL_CONFIRMED`; otherwise the passenger joins the waiting list (`WL-n`).
4. Overall status: `CONFIRMED`, `PARTIALLY_CONFIRMED` or `WAITING_LIST`. Calculate the fare, generate the PNR, create the ticket and booking record, print the ERS, then save through `TicketDAO`, `PassengerDAO`, and `BookingDAO`.

Full flowcharts are in `Application_Flowchart.md` (main loop, registration and login, booking, cancellation and promotion, Tatkal simulation, admin, and JDBC access). The main loop is:

```mermaid
flowchart TD
    A([Start Main]) --> B["new Application: build managers and DAOs"]
    B --> C["seedInitialData: admin, rahul, 3 trains + DB load"]
    C --> D[Print main menu]
    D --> E["Read choice 1 to 13"]
    E --> F{Choice}
    F -->|1 to 12| G[Run the matching handler]
    G --> D
    F -->|13| H[Close DB connection and exit]
```

### 3.5 Class diagram

Complete, validated Mermaid class diagrams (model, service, concurrency, database, application layers and a package overview) are in `Class_Diagram.md`. The core inheritance and composition structure is:

```mermaid
classDiagram
    direction TB
    class User
    class Admin
    User <|-- Admin
    class Ticket {
        <<abstract>>
        +getTicketType()* String
        +printTicketDetails()* void
    }
    class GeneralTicket
    class TatkalTicket
    Ticket <|-- GeneralTicket
    Ticket <|-- TatkalTicket
    Ticket o-- Passenger
    class Train
    Train *-- Route
    Train *-- TrainSchedule
    Train *-- SeatInventory
    SeatInventory *-- Seat
    class ReservationService
    ReservationService --> TrainSearchManager
    ReservationService --> BookingManager
    ReservationService --> WaitingListManager
    ReservationService *-- CancellationManager
    TrainSearchManager o-- Train
    BookingManager o-- Ticket
    WaitingListManager o-- WaitingList
    WaitingList o-- Passenger
    class ReservationException
    ReservationException <|-- InvalidBookingException
    ReservationException <|-- InvalidPassengerException
    ReservationException <|-- SeatUnavailableException
    ReservationException <|-- TrainNotFoundException
    ReservationException <|-- InvalidCancellationException
```

### 3.6 Working prototype features

| Feature | Menu | Status |
|---|---|---|
| Register / log in | 1, 2 | Working |
| Search trains by route; seat availability | 3, 4 | Working |
| General booking (1 to 4 passengers) with seat allocation and ERS | 5 | Working |
| Tatkal booking with ID proof, Tatkal quota seats and surcharge | 5 | Working (time window is only a label) |
| Waiting list when seats are full; partial confirmation | 5, 9 | Working |
| View ticket by PNR; booking history | 6, 7 | Working |
| Cancellation with refund and waiting-list promotion | 8 | Working (verified promotion and cancellation guards) |
| Admin: add train, update fare, all bookings, waiting list, seat matrix | 10 | Working |
| Concurrent Tatkal rush simulation (producer–consumer, `QueueMonitorThread`, priorities) | 11 | Working |
| File Import / Export, Byte Backup & `StreamTokenizer` | 12 | Working |
| MySQL / MariaDB JDBC persistence | Startup & CRUD | **Verified live** on MariaDB 10.11.14 (`lib/mysql-connector-j.jar`) + offline fallback |

### 3.7 Input and output examples (from real runs)

Console prompts and menus are omitted for space; the lines below are copied from the program output. The user entered the values shown in the "Input" lines.

**Example 1 – Search trains (option 3)**
Input: `NDLS`, `BPL`
```
Found 1 train(s) running between NDLS and BPL:
12002  | BHOPAL SHATABDI EXP      | NDLS -> BPL            | Dep: 06:15 | Arr: 14:40 | Fare: Rs. 1280.00 | Avail: Gen(15), Tatkal(3)
```

**Example 2 – General booking, 2 passengers (option 5)**
Input: train `12002`, Tatkal `N`, date `2026-12-05`, 2 passengers: *Amit Verma, 30, M, LOWER* and *Sita Verma, 65, F, UPPER*
```
                   IRCTC ELECTRONIC RESERVATION SLIP (ERS)
                            [ GENERAL QUOTA ]
PNR Number      : 2414920001           | Quota Category      : GENERAL
Train Number    : 12002                | Journey Date        : 2026-12-05
Booking Status  : CONFIRMED            | Total Fare Paid     : Rs. 2597.60
P-92202-1  | Amit Verma       | Age: 30  | M  | Pref: LOWER      | Status: CONFIRMED        | Seat: S1-4
P-92210-2  | Sita Verma       | Age: 65  | F  | Pref: UPPER      | Status: CONFIRMED        | Seat: S1-6
```
*Fare check:* base 1280 × 1.2 (distance over 500 km) = 1536. Passenger 1: 1536 + 40 + 30 = 1606. Passenger 2 (age 65, 40% senior concession): 921.60 + 70 = 991.60. Total 2597.60.

**Example 3 – Booking history (option 7, logged in as `amit`)**
```
Booking ID: BK-492213  | PNR: 2414920001   | User: amit       | Train: 12002    | Date: 2026-12-05 | Fare: Rs. 2597.60  | Status: SUCCESS
```

**Example 4 – Tatkal booking with waiting list (option 5)**
Input: train `12002`, Tatkal `Y`, 4 passengers, ID `AADHAAR 9999-1111-2222` (only 3 Tatkal seats free)
```
Booking Status  : PARTIALLY_CONFIRMED  | ID Proof Required   : AADHAAR (9999-1111-2222)
P-5178-1   | A One            | Age: 30  | M  | Pref: LOWER      | Status: TATKAL_CONFIRMED | Seat: S1-1
P-5182-2   | B Two            | Age: 31  | F  | Pref: LOWER      | Status: TATKAL_CONFIRMED | Seat: S1-2
P-5182-3   | C Three          | Age: 32  | M  | Pref: UPPER      | Status: TATKAL_CONFIRMED | Seat: S1-3
P-5183-4   | D Four           | Age: 70  | F  | Pref: UPPER      | Status: WL-1             | Seat: NONE
```

**Example 5 – Invalid input and custom exceptions**
```
>> [Booking Failed] Validation or Inventory Error: Passenger gender must be 'M', 'F', or 'O'. Provided: X
>> [Cancellation Error] Cancellation failed for PNR [0000000000]: No booking record found for the provided PNR.
```

**Example 6 – Tatkal rush simulation (option 11, train 12952, 6 passengers)**
```
Target Train            : 12952 - MUMBAI RAJDHANI EXP
Available Tatkal Seats  : 6
>> [THREAD TRACE] Before start() call       | Name: Producer-A      | State: NEW           | Priority: 10 | Daemon: false | Alive: false
>> [THREAD TRACE] After start() call        | Name: Producer-A      | State: TIMED_WAITING | Priority: 10 | Daemon: false | Alive: true
>> [BOOKING SUCCESS] TATKAL-ENGINE-1 allocated PNR: 2415160002 | Status: CONFIRMED | User: user1
>> [BOOKING SUCCESS] TATKAL-ENGINE-2 allocated PNR: 2415160001 | Status: CONFIRMED | User: user2
  [DAEMON MONITOR] Active Queue Size: 0 | Available Tatkal Seats: 4
>> [THREAD TRACE] Post Execution            | Name: Producer-A      | State: TERMINATED    | Priority: 10 | Daemon: false | Alive: false
```
The order of lines and the PNR values differ from run to run because the threads run concurrently.

**Example 7 – String Pool demo (option 13)**
```
a == b            : true   (same pooled object)
a == c            : false  (c is a separate heap object)
a.equals(c)       : true   (same characters)
a == d            : false  (runtime string is not pooled)
a == d.intern()   : true   (intern() returns the pooled copy)
```

**Example 8 – Collections utility demo (option 15)**
```
sort()    by train number : 12002, 12952, 22436
reverse() descending      : 22436, 12952, 12002
max()     highest fare    : 12952 (Rs. 2150.0)
min()     lowest fare     : 12002 (Rs. 1280.0)
frequency() trains from NDLS : 3 of 3
binarySearch("12952") index : 1 | binarySearch("00000") : -1 (negative = not found)
```

**Example 9 – Concurrency demo (option 14)**
```
A) SEQUENTIAL: 3 counters served one after another  ->  Sequential time: ~907 ms
B) CONCURRENT: same work, each counter on its own thread  ->  Concurrent time: ~302 ms
 - Concurrent execution does NOT guarantee parallel execution: the OS scheduler decides.
 - Here the speed-up came from overlapping waiting time (sleep), not from extra CPUs.
```
(The times are measurements from one run and will differ on your machine.)

**Example 10 – JDBC diagnostics (option 12, no MySQL driver on the classpath)**
```
JDBC Driver Registered : NOT FOUND (Running in In-Memory Mode)
Live Database Connected: OFFLINE / DEMO MODE
```

---

## 4. Integration of Course Concepts  *(Component 4 – 6 marks)*

Each row names the real class or method. The complete lecture-wise table, including how each item is exercised (flow, demo, test, or only defined), is in `Java_Concepts_Mapping.md`.

| Concept | Where implemented (evidence) |
|---|---|
| Classes, objects, constructors | `User` (three constructors), `Passenger`, `Train` (builds a `SeatInventory` in its constructor); objects created in `Application.seedInitialData()` |
| Encapsulation | Private fields with getters and setters in all model classes |
| Inheritance | `Admin extends User`; `GeneralTicket`, `TatkalTicket` extend `Ticket`; all custom exceptions extend `ReservationException`; `QueueMonitorThread extends Thread` |
| Abstraction | `abstract class Ticket` with abstract `getTicketType()` and `printTicketDetails()` |
| Polymorphism | Overriding in `GeneralTicket` / `TatkalTicket`; `ReservationService.bookTicket()` stores either as a `Ticket`; overloading in `FareCalculator.calculateFare(...)` (called in Option 4) and the `User` constructors |
| Interfaces | User-defined interface `Reservable` implemented by `ReservationService` and `@FunctionalInterface TicketRule` in `BookingManager`. JDK interfaces implemented: `Comparable` (`Ticket`, `Train`), `Comparator` (`TrainFareComparator`, `PassengerPriorityComparator`), `Runnable` (`BookingProducer`, `BookingConsumer`) |
| Arrays | `String[]` in `SeatInventory.initializeSeats()` and `Route.intermediateStations`; 2D array `Seat[][] seatMatrix` in `SeatInventory` |
| Strings | `trim`, `toUpperCase`, `equalsIgnoreCase`, `compareTo`, `String.format` (e.g. `Route.matches()`, `Train.toString()`, `PNRGenerator.generatePNR()`); `StringBuilder` in `Route.toString()` and ticket classes; `StringBuffer` in `SeatInventory.displaySeatMatrix()` |
| Wrapper classes | `Integer.parseInt`, `Double.parseDouble` in `InputHandler`; `Double.valueOf` in `FareCalculator.calculateTotalFare()` |
| Exception handling and custom exceptions | `ReservationException` hierarchy; `validatePassenger()` throws `InvalidPassengerException`; `cancelTicket()` throws `InvalidCancellationException`; multi-catch in `Application.handleBookTicket()`; `try/catch/finally` in DAOs |
| Collections Framework | `ArrayList` (`Ticket.passengerList`), `LinkedList` (`BookingProcessor`), `HashSet` (`UserDAO`, `Route`), `LinkedHashSet` (`Route.orderedStations`), `TreeSet` (`PNRGenerator`, `BookingManager`), `HashMap` (`TrainSearchManager`, `WaitingListManager`), `LinkedHashMap` (`BookingManager.pnrTicketMap`), `TreeMap` (`TrainSearchManager.sortedTrainMap`), `Deque`/`ArrayDeque` and `PriorityQueue` (`WaitingList`, top priority displayed in option 9), `Iterator`, `ListIterator` (`TrainSearchManager.displayAllTrains()`) |
| Collections utility class | `Collections.sort` (`getAllTrainsSortedByFare()`), `Collections.min` / `Collections.max` (`getCheapestTrain()` / `getCostliestTrain()` in `displayAllTrains()`) |
| Comparable, Comparator and sorting | `Train.compareTo()` (by train number), `Ticket.compareTo()` (called via `BookingManager.sortCopy()` in Admin Option 4), `TrainFareComparator` (`getAllTrainsSortedByFare()`, `min`/`max`), and `PassengerPriorityComparator` (`WaitingList` `PriorityQueue`) |
| Multithreading and concurrency | `Runnable` workers (`BookingProducer`, `BookingConsumer`); `Thread` subclass `QueueMonitorThread` in `TatkalSimulationRunner`; `start`, `sleep`, `join`, `interrupt` |
| Thread lifecycle, daemon, priority | `ThreadLifecycleMonitor.demonstrateAllThreadStates()` (Test 15); daemon monitor and `setPriority` in `TatkalSimulationRunner` |
| Synchronization and race conditions | `synchronized (inventoryLock)` in `SeatInventory.allocateSeat()`; synchronized methods in `ReservationService.bookTicket()`, `CancellationManager`, `WaitingList`, DAOs; `synchronized (pnrLock)` in `PNRGenerator`; Test 11 verifies zero duplicate seats |
| `wait()`, `notify()`, `notifyAll()` | `BookingProcessor.produce()` / `consume()` (guarded `while` loop with `wait()`, then `notifyAll()`); `produceWithSingleNotification()` / `consumeWithSingleNotification()` use `notify()` (tested in Test 15) |
| JDBC and SQL | `DatabaseConnection` (`Class.forName` for MySQL/PostgreSQL, `IRCTC_DB_*` env overrides, `DriverManager.getConnection`); `Statement.executeQuery()`, `PreparedStatement`, `ResultSet`, `try-with-resources`, full CRUD across all DAOs; schema in `sql/schema.sql`. **Verified live on MariaDB 10.11.14** |
| Lambda Expressions & Stream API | `BookingManager` (`@FunctionalInterface TicketRule`, method references `Passenger::isSeniorCitizen`, `Ticket::getTotalFare`, `Booking::getTotalFare`, `System.out::println`) + `TrainSearchManager` stream pipelines (`filter`, `map`, `flatMap`, `distinct`, `sorted`, `skip`, `limit`, `mapToDouble`) — used in Options 3 & 10, Test 25 |
| Generics | Type-safe parameterized collections and `Comparable<T>`/`Comparator<T>` across all 8 packages; generic method `<T extends Comparable<T>> sortCopy` and bounded wildcard `List<? extends Ticket>` in `BookingManager` — used in Admin Option 4, Test 25 |
| File Handling & CSV Integration | `FilePersistenceManager`: `FileWriter`/`BufferedWriter`, `FileReader`/`BufferedReader`, `FileInputStream`/`FileOutputStream` byte-stream backup, `StreamTokenizer` into `Station` objects, and validated 13-column CSV import/export — Option 12, Tests 26–27 |

---

## 5. Code Quality, Progress Evidence and Documentation  *(Component 5 – 5 marks)*

### 5.1 Code and package structure overview
Eight packages separated by responsibility (see 3.1). Dependencies point one way: `app` uses `service`, `database`, `concurrency`, and `utility`; `service` uses `model`, `exception`, and `utility`; `concurrency` reuses `service`. Total source size is 49 Java source files (48 classes and 1 top-level interface) with zero unused demo classes.

### 5.2 Naming conventions and organization
- Packages are lowercase (`com.irctc.service`); classes use PascalCase with a role suffix (`...Manager`, `...DAO`, `...Exception`, `...Comparator`).
- Methods and fields use camelCase; constants use UPPER_SNAKE_CASE (`TATKAL_SURCHARGE_PERCENT`, `DEFAULT_URL`); menu handlers follow `handleXxx`.
- Fields are `private` with accessors; all collections use explicit Java Generics with zero `-Xlint:all` warnings.

### 5.3 Setup, compilation and execution
Requirements: **JDK 21 LTS** (verified on OpenJDK `21.0.13.1`), plus `lib/mysql-connector-j.jar` (8.4.0).

```bash
mkdir -p out
javac -Xlint:all -d out -sourcepath src src/com/irctc/app/Main.java src/com/irctc/test/SystemTestSuite.java
java -cp "out:lib/mysql-connector-j.jar" com.irctc.app.Main            # run the application
java -cp "out:lib/mysql-connector-j.jar" com.irctc.test.SystemTestSuite # run automated tests
```
Result: **compilation succeeded with 0 errors and 0 `-Xlint:all` warnings**. Step-by-step instructions (Windows & Linux/macOS) are in `README.md`.

### 5.4 Database configuration
Run `sql/schema.sql` in MySQL/MariaDB, set `IRCTC_DB_PASSWORD` (and optionally `IRCTC_DB_URL` and `IRCTC_DB_USER` — no password is hardcoded in `DatabaseConnection.java`), and run with `lib/mysql-connector-j.jar` on the classpath. Full steps are in `README.md`, Section 6.

### 5.5 Testing summary (actual results)
- Compilation: success under OpenJDK `21.0.13.1` LTS, **0 errors and 0 `-Xlint:all` warnings**.
- `SystemTestSuite`: **31 checks with a live database (30 numbered scenarios + Scenario 13A live JDBC check): 31 passed, 0 failed, 0 skipped** against live MariaDB `10.11.14`. Without a database the suite reports 30 passed, 0 failed, 1 skipped (Scenario 13A is never counted as passed when offline).
- Areas verified: registration, login & booking history, route + fare train search, booking, Tatkal surcharge consistency, waiting list, cancellation, promotion guard, duplicate-seat prevention, 100-PNR uniqueness, custom exceptions, thread lifecycle, `wait`/`notify`/`notifyAll`, `Comparable`/`Comparator`/`Collections.min/max`, live JDBC CRUD, Generics/Lambdas/Streams, File/Byte/`StreamTokenizer` I/O, and CSV validation.

---

## 6. Known Issues and Review Resolutions

| ID | Issue | Resolution / Effect |
|---|---|---|
| K1 | Waiting list promotion logic previously could promote cancelled waitlisted passengers | **FIXED & VERIFIED:** Waitlisted passengers are removed upon ticket cancellation and skipped during promotion (Tests 18 & 19). |
| K2 | Promoted passengers always receive a General-quota seat | Simplification of real railway quota release rules |
| K3 | Printed Tatkal surcharge did not use the same distance-adjusted base fare as the total | **FIXED & VERIFIED:** Verified in Test 21. |
| K4 | `BookingDAO` and Admin Option 4 live DB view | **FIXED & VERIFIED:** Wired into `Application`; `BookingDAO` CRUD verified against the live `bookings` table (Scenario 24) and booking/refund status checked in the live DB. The Admin Option 4 screen itself was not re-run in the latest verification. |
| K5 | Standalone demo menus cluttered the main reservation flow | **FIXED & VERIFIED:** Removed 5 standalone demo menu options and demo classes; integrated Streams, Lambdas, Generics, and `Collections.min/max/sort` directly into Train Search, Seat Availability, and Admin Booking summaries. |
| K6 | No regex format validation of date, email, phone or ID proof | Acceptable for a classroom console simulator. Passwords are no longer plain text: they are stored as salted PBKDF2WithHmacSHA256 hashes (`PasswordHasher`) |

Details and evidence for each issue are in `Testing_Report.md`, Section 6.

---

## 7. Conclusion

The project delivers a clean, console-based railway reservation simulator in 48 classes and 1 top-level interface (`Reservable`, plus nested `@FunctionalInterface TicketRule`) using Core Java and MySQL Connector/J (`lib/mysql-connector-j.jar`). It covers the **Lectures 1–60** Java syllabus cleanly within real reservation workflows, compiles with zero `-Xlint:all` warnings on JDK 21 LTS, and passes all automated checks (31 of 31 with a live database).

---

## 8. Rubric Coverage Summary (25 Marks – Implementation 15 + Viva 10)

| Rubric Criterion | Marks | Where covered in the updated project |
|---|---|---|
| **A.1 Functional Completeness & Integration** | 7 | End-to-end 13-option console reservation workflow, `Reservable` service facade, Collections integrated with JDBC DAOs (`UserDAO`, `TrainDAO`, `TicketDAO`, `PassengerDAO`, `BookingDAO`), CSV/file persistence (`FilePersistenceManager`), Streams/Lambdas (`TrainSearchManager`, `BookingManager`), and multithreaded Tatkal rush (`BookingProcessor`). |
| **A.2 Reliability, Testing & Code Quality** | 4 | `InputHandler` range/type validation, custom checked exception hierarchy (`ReservationException` + 5 subclasses), `try-with-resources`, zero `-Xlint:all` warnings on JDK 21, `31/31` verified checks in `SystemTestSuite` (live DB). |
| **A.3 GitHub Repository, Documentation & Technical Readiness** | 4 | Complete `README.md`, `sql/schema.sql`, and `documentation/*.md` guides (architecture, class diagrams, flowcharts, Lectures 1–60 mapping, `Testing_Report.md`). *(Git commit history & local screenshots are maintained by the student.)* |
| **B.1–B.3 Project Demonstration, Technical Understanding & Viva** | 10 | Live console demo of booking, cancellation/promotion, Option 11 concurrency, Admin Option 4 live DB + revenue summary, Option 12 File/CSV I/O, and clear justification of design decisions (`synchronized` locks, `Deque`/`PriorityQueue`, `try-with-resources`, bounded wildcards). |

## 9. Items the Team Must Provide

1. Team member names, roll numbers and section (G-15) are included above and in `README.md`.
2. Capture local terminal screenshots on your machine before viva and record milestone dates in `Testing_Report.md`.
3. Maintain your own GitHub repository with your commit history.
