# Class Diagram – IRCTC Tatkal Railway Reservation Simulator

All diagrams are written in [Mermaid](https://mermaid.js.org/) and are based on the **actual classes, fields and methods** in `src/com/irctc/` (49 Java files: 48 classes + 1 top-level interface, 8 packages). To view them, paste the code blocks into <https://mermaid.live> or open this file in VS Code (Markdown Preview Mermaid Support) or GitHub.

Notation: `<|--` inheritance, `..|>` implements an interface, `*--` composition (part is created and owned by the whole), `o--` aggregation (holds a collection or reference), `-->` uses/association, `..>` depends on.

Notes about the code that explain the diagrams:
- The project uses **type-safe generic collections** (e.g., `ArrayList<Passenger>`, `HashMap<String, Train>`, `Comparable<Ticket>`, `Comparator<Train>`).
- The project defines the user-defined interfaces `Reservable` (implemented by `ReservationService`) and nested `@FunctionalInterface TicketRule` (`BookingManager.TicketRule`), and implements JDK interfaces `Runnable`, `Comparable<T>`, and `Comparator<T>`.
- Getters and setters are omitted for readability. Only important methods are listed.

---

## 1. Package overview

```mermaid
flowchart LR
    app["com.irctc.app<br/>Main, Application, MenuManager, InputHandler"]
    service["com.irctc.service<br/>Reservable, ReservationService, BookingManager, CancellationManager, TrainSearchManager, WaitingListManager, WaitingList, Train"]
    model["com.irctc.model<br/>User, Admin, Ticket, GeneralTicket, TatkalTicket, Passenger, Booking, BookingRequest, Route, TrainSchedule, Seat, SeatInventory, Station"]
    concurrency["com.irctc.concurrency<br/>BookingProcessor, BookingProducer, BookingConsumer, TatkalSimulationRunner"]
    database["com.irctc.database<br/>DatabaseConnection, UserDAO, TrainDAO, TicketDAO, PassengerDAO, BookingDAO"]
    exception["com.irctc.exception<br/>ReservationException and 5 subclasses"]
    utility["com.irctc.utility<br/>FareCalculator, PNRGenerator, TrainFareComparator, PassengerPriorityComparator, ThreadLifecycleMonitor, FilePersistenceManager, PasswordHasher"]
    test["com.irctc.test<br/>SystemTestSuite"]

    app --> service
    app --> database
    app --> concurrency
    app --> utility
    service --> model
    service --> exception
    service --> utility
    concurrency --> service
    concurrency --> model
    database --> model
    test --> app
    test --> service
    test --> concurrency
    test --> database
```

---

## 2. Model package (data classes and inheritance)

```mermaid
classDiagram
    direction TB

    class User {
        -String username
        -String passwordHash
        -String fullName
        -String email
        -String phone
        -String role
        +verifyPassword(String) boolean
        +getPasswordHash() String
        +setPassword(String) void
        +isAdmin() boolean
    }
    class Admin {
        -String employeeId
        -String department
    }
    User <|-- Admin

    class Ticket {
        <<abstract>>
        -String pnr
        -String trainNumber
        -String journeyDate
        -ArrayList passengerList
        -double totalFare
        -String bookingStatus
        -long bookingTimestamp
        +addPassenger(Passenger) void
        +getTicketType()* String
        +printTicketDetails()* void
        +compareTo(Object) int
    }
    class GeneralTicket {
        -String quotaCategory
        +getTicketType() String
        +printTicketDetails() void
    }
    class TatkalTicket {
        -double tatkalCharges
        -String idProofType
        -String idProofNumber
        -String bookingTimeWindow
        +getTicketType() String
        +printTicketDetails() void
    }
    class Comparable {
        <<interface>>
    }
    Ticket ..|> Comparable
    Ticket <|-- GeneralTicket
    Ticket <|-- TatkalTicket

    class Passenger {
        -String passengerId
        -String name
        -int age
        -String gender
        -String berthPreference
        -String allocatedSeatNumber
        -String bookingStatus
        -int waitingListNumber
        +isSeniorCitizen() boolean
    }
    Ticket o-- Passenger : passengerList

    class Booking {
        -String bookingId
        -String pnr
        -String userId
        -String trainNumber
        -String bookingDate
        -double totalFare
        -String paymentStatus
        -String transactionReference
    }

    class BookingRequest {
        -String requestId
        -String trainNumber
        -ArrayList passengerList
        -boolean isTatkal
        -String journeyDate
        -String idProofType
        -String idProofNumber
        -long requestTimestamp
    }
    BookingRequest --> User : user
    BookingRequest o-- Passenger : passengerList

    class Route {
        -String sourceStation
        -String destinationStation
        -double distanceInKm
        -String[] intermediateStations
        -HashSet stationCodeSet
        -LinkedHashSet orderedStations
        +containsStation(String) boolean
        +matches(String, String) boolean
    }
    class TrainSchedule {
        -String departureTime
        -String arrivalTime
        -double durationHours
        -String operatingDays
    }
    class Seat {
        -String seatNumber
        -String coachType
        -String berthType
        -boolean isTatkalQuota
        -boolean isBooked
        -String bookedPassengerId
        +allocate(String) boolean
        +release() void
    }
    class SeatInventory {
        -Seat[][] seatMatrix
        -int totalCoaches
        -int seatsPerCoach
        -Object inventoryLock
        +allocateSeat(String, boolean, String) Seat
        +releaseSeat(String) synchronized boolean
        +getAvailableGeneralSeats() synchronized int
        +getAvailableTatkalSeats() synchronized int
        +displaySeatMatrix() String
    }
    SeatInventory *-- Seat : 2D array

    class Station {
        -String stationCode
        -String stationName
        -int platformCount
    }
```

`Station` is instantiated by `FilePersistenceManager.parseStationsWithStreamTokenizer()` (menu option 12 and Test Scenario 26).

---

## 3. Service package and exceptions

```mermaid
classDiagram
    direction LR

    class Train {
        -String trainNumber
        -String trainName
        -double baseFare
        -double tatkalFare
        +getAvailableGeneralSeats() int
        +getAvailableTatkalSeats() int
        +compareTo(Object) int
    }
    class Comparable {
        <<interface>>
    }
    Train ..|> Comparable
    Train *-- Route
    Train *-- TrainSchedule
    Train *-- SeatInventory

    class TrainSearchManager {
        -HashMap trainMap
        -TreeMap sortedTrainMap
        +addTrain(Train) void
        +findTrainByNumber(String) Train
        +searchByRoute(String, String) ArrayList
        +filterTrains(Predicate) List
        +getDistinctStationsServed() List
        +getAllTrainsSortedByNumber() ArrayList
        +getAllTrainsSortedByFare() ArrayList
        +getCheapestTrain() Train
        +getCostliestTrain() Train
        +displayAllTrains() void
    }
    TrainSearchManager o-- Train

    class BookingManager {
        -LinkedHashMap pnrTicketMap
        -HashMap bookingRecordMap
        -TreeSet allIssuedPnrs
        +recordBooking(Ticket, Booking) void
        +getTicketByPnr(String) Ticket
        +getBookingsByUser(String) ArrayList
        +getActiveTickets() List
        +getTopBookingsPage(int, int) List
        +getDistinctSeniorPassengers() List
        +sumTicketFares(List~? extends Ticket~)$ double
    }
    BookingManager o-- Ticket
    BookingManager o-- Booking

    class WaitingList {
        -String trainNumber
        -Deque waitingDeque
        -PriorityQueue priorityWaitingQueue
        +addPassenger(Passenger) void
        +addEmergencyTatkalPassenger(Passenger) void
        +pollNextPassenger() Passenger
        +pollPriorityPassenger() Passenger
    }
    class WaitingListManager {
        -HashMap waitingLists
        +getOrCreateWaitingList(String) WaitingList
        +addToWaitingList(String, Passenger) void
        +promoteNextPassenger(String) Passenger
        +displayWaitingList(String) void
    }
    WaitingListManager o-- WaitingList
    WaitingList o-- Passenger

    class CancellationManager {
        +cancelTicket(String) double
        -promoteWaitingListPassengers(Train, int) void
    }
    class Reservable {
        <<interface>>
        +bookTicket(BookingRequest) Ticket
        +cancelTicket(String) double
        +getTicketByPnr(String) Ticket
        +getUserBookings(String) ArrayList
    }
    class ReservationService {
        +validatePassenger(Passenger) void
        +bookTicket(BookingRequest) Ticket
        +cancelTicket(String) double
        +getTicketByPnr(String) Ticket
        +getUserBookings(String) ArrayList
    }
    ReservationService ..|> Reservable
    ReservationService --> TrainSearchManager
    ReservationService --> BookingManager
    ReservationService --> WaitingListManager
    ReservationService *-- CancellationManager
    CancellationManager --> BookingManager
    CancellationManager --> TrainSearchManager
    CancellationManager --> WaitingListManager
    ReservationService ..> FareCalculator
    ReservationService ..> PNRGenerator
    ReservationService ..> BookingRequest
    ReservationService ..> Ticket

    class FareCalculator {
        +calculateTotalFare(double, ArrayList, boolean, double)$ double
        +calculateFare(double, int)$ double
        +calculateFare(double, int, boolean)$ double
    }
    class PNRGenerator {
        -long sequenceCounter
        -TreeSet issuedPnrs
        +generatePNR()$ String
        +isValidPNR(String)$ boolean
    }
    class Comparator {
        <<interface>>
    }
    class TrainFareComparator {
        +compare(Object, Object) int
    }
    class PassengerPriorityComparator {
        +compare(Object, Object) int
    }
    TrainFareComparator ..|> Comparator
    PassengerPriorityComparator ..|> Comparator
    TrainSearchManager ..> TrainFareComparator
    WaitingList ..> PassengerPriorityComparator

    class Exception {
        <<JDK class>>
    }
    class ReservationException
    class InvalidBookingException
    class InvalidPassengerException
    class SeatUnavailableException
    class TrainNotFoundException
    class InvalidCancellationException
    Exception <|-- ReservationException
    ReservationException <|-- InvalidBookingException
    ReservationException <|-- InvalidPassengerException
    ReservationException <|-- SeatUnavailableException
    ReservationException <|-- TrainNotFoundException
    ReservationException <|-- InvalidCancellationException
```

`SeatUnavailableException` exists and is caught in `Application.handleBookTicket()`, but `ReservationService.bookTicket()` does not throw it: when no seat is free the passenger is placed on the waiting list instead.

---

## 4. Concurrency package

```mermaid
classDiagram
    direction LR

    class Runnable {
        <<interface>>
        +run() void
    }
    class BookingProcessor {
        -LinkedList requestQueue
        -int capacity
        -boolean isShutdown
        +produce(BookingRequest) synchronized void
        +consume() synchronized BookingRequest
        +produceWithSingleNotification(BookingRequest) synchronized void
        +consumeWithSingleNotification() synchronized BookingRequest
        +shutdown() synchronized void
    }
    class BookingProducer {
        -String producerName
        -ArrayList requestsToProduce
        +run() void
    }
    class BookingConsumer {
        -String consumerName
        +run() void
    }
    class TatkalSimulationRunner {
        +runSimulation(String, int) void
    }
    class ThreadLifecycleMonitor {
        +printThreadState(Thread, String)$ void
        +demonstrateAllThreadStates()$ boolean
    }

    BookingProducer ..|> Runnable
    BookingConsumer ..|> Runnable
    BookingProducer --> BookingProcessor : produce
    BookingConsumer --> BookingProcessor : consume
    BookingConsumer --> ReservationService : bookTicket
    TatkalSimulationRunner --> ReservationService
    TatkalSimulationRunner ..> BookingProcessor : creates
    TatkalSimulationRunner ..> BookingProducer : creates 2 threads
    TatkalSimulationRunner ..> BookingConsumer : creates 2 threads
    TatkalSimulationRunner ..> ThreadLifecycleMonitor
    BookingProcessor o-- BookingRequest
```

`TatkalSimulationRunner` also defines a private `QueueMonitorThread` subclass extending `Thread` for the background daemon monitor.

---

## 5. Database (JDBC) package

```mermaid
classDiagram
    direction LR

    class DatabaseConnection {
        +String DEFAULT_DRIVER$
        +String DEFAULT_URL$
        +String DEFAULT_USER$
        +String ENV_DB_PASSWORD$
        +getConnection()$ Connection
        +isDriverAvailable()$ boolean
        +isPasswordConfigured()$ boolean
        +isConnected()$ boolean
        +verifyLiveConnection()$ boolean
        +closeConnection()$ void
        +printStartupStatus()$ void
    }
    class UserDAO {
        -HashMap inMemoryUserMap
        -HashSet registeredUsernames
        +saveUser(User) boolean
        +findUserByUsername(String) User
        +deleteUser(String) boolean
        +authenticate(String, String) boolean
    }
    class TrainDAO {
        +saveTrain(Train) boolean
        +findTrainByNumber(String) Train
        +loadAllTrains() ArrayList~Train~
        +updateTrainFare(String, double) boolean
        +deleteTrain(String) boolean
    }
    class TicketDAO {
        +saveTicket(Ticket) boolean
        +findTicketByPnr(String) Ticket
        +updateTicketStatus(String, String) boolean
    }
    class PassengerDAO {
        +savePassenger(Passenger, String) boolean
        +findPassengersByPnr(String) ArrayList~Passenger~
    }
    class BookingDAO {
        +saveBooking(Booking) boolean
        +findBookingById(String) Booking
        +findBookingsByUserId(String) ArrayList~Booking~
        +updatePaymentStatusByPnr(String, String) boolean
        +findAllBookings() ArrayList~Booking~
    }

    UserDAO ..> DatabaseConnection
    TrainDAO ..> DatabaseConnection
    TicketDAO ..> DatabaseConnection
    PassengerDAO ..> DatabaseConnection
    BookingDAO ..> DatabaseConnection
    UserDAO ..> User
    TrainDAO ..> Train
    TicketDAO ..> Ticket
    PassengerDAO ..> Passenger
    BookingDAO ..> Booking
```

Each DAO keeps an in-memory `HashMap` as a fallback and uses JDBC `PreparedStatement`/`ResultSet` only when `DatabaseConnection.getConnection()` returns a live connection.

---

## 6. Application (console) layer

```mermaid
classDiagram
    direction LR

    class Main {
        +main(String[])$ void
    }
    class Application {
        -User currentUser
        +start() void
        -seedInitialData() void
        -handleRegister() void
        -handleLogin() void
        -handleSearchTrains() void
        -handleCheckSeatAvailability() void
        -handleBookTicket() void
        -handleViewTicketUsingPnr() void
        -handleViewBookingHistory() void
        -handleCancelTicket() void
        -handleViewWaitingList() void
        -handleRunTatkalSimulation() void
        -handleAdminSection() void
        -handleFileOperations() void
    }
    class MenuManager {
        +printWelcomeBanner()$ void
        +printMainMenu(String)$ void
        +printAdminMenu(String)$ void
    }
    class InputHandler {
        -Scanner scanner
        +readString(String) String
        +readNonEmptyString(String) String
        +readInt(String, int, int) int
        +readDouble(String, double) double
        +readYesNo(String) boolean
    }
    class FilePersistenceManager {
        +exportTicketToTextFile(Ticket, String)$ boolean
        +copyFileWithByteStreams(String, String)$ long
        +exportTrainsToCsv(List~Train~, String)$ boolean
        +importTrainsFromCsv(String, TrainSearchManager, TrainDAO)$ int
        +exportBookingsToCsv(List~Booking~, String)$ boolean
        +parseStationsWithStreamTokenizer(String)$ List~Station~
        +parseCsv(String)$ List~CsvRecord~
        +escapeCsv(String)$ String
        +toCsvLine(String[])$ String
    }
    class PasswordHasher {
        +hash(String)$ String
        +verify(String, String)$ boolean
        +isHashed(String)$ boolean
    }

    Main --> Application
    Application --> MenuManager
    Application --> InputHandler
    Application --> ReservationService
    Application --> TrainSearchManager
    Application --> BookingManager
    Application --> WaitingListManager
    Application --> TatkalSimulationRunner
    Application --> UserDAO
    Application --> TrainDAO
    Application --> TicketDAO
    Application --> PassengerDAO
    Application --> BookingDAO
    Application ..> FilePersistenceManager
    User ..> PasswordHasher
    UserDAO ..> PasswordHasher
    Application --> User : currentUser
```

`BookingDAO` is actively called by `Application` during booking (`saveBooking`), cancellation (`updatePaymentStatusByPnr("REFUNDED")`), and booking-history lookup (`findBookingsByUserId`).
