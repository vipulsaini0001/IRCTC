# Java Concepts Mapping (Lecture-wise)

This file maps each Java course topic to the **actual classes and methods** in the project. Every entry was checked against the source code in `src/com/irctc/`.

**How to read the "Status" column**
- **Flow** = executed during normal use of the menus.
- **Simulation** = executed by the concurrent Tatkal rush simulation (option 11).
- **Test** = executed by `SystemTestSuite`.
- **Defined** = the code exists and compiles, not called in the standard console path.

**About lecture numbers.** The grouping below matches the official syllabus (*25CSE0202 / Programming in Java*, **Lectures 1–60**): OOP (1–5), Strings/Arrays/Wrappers (6–9), Exceptions (10–12), Console/Validation (13–15), Collections (16–22), Sorting (23–25), Multithreading & Synchronization (26–33), JDBC/SQL (34–42), Lambdas & Streams (43–46), Generics (47–48), File Handling & CSV (49–54), and Project Integration/Testing/Documentation (55–60).

---

## Lectures 1–5: Object-Oriented Programming basics

| Concept | Where it is implemented | Status |
|---|---|---|
| Classes and objects | 48 classes plus 1 top-level interface `Reservable` (49 Java source files total), e.g. `Train`, `Ticket`, `Passenger`, `Booking`, `FilePersistenceManager`; objects are created in `Application.seedInitialData()` and `ReservationService.bookTicket()` | Flow |
| Constructors (default, parameterized, overloaded) | `User()`, `User(6 args)`, `User(5 args)`; `Passenger(String,String,int,String,String)`; `Train(...)` builds its own `SeatInventory` | Flow |
| `this` keyword | `User(String, ...)` constructors (`this.username = username`); all model classes | Flow |
| Encapsulation | Private fields with getters and setters in all model classes (e.g. `Seat`, `Passenger`, `Booking`) | Flow |
| Inheritance | `Admin extends User`; `GeneralTicket` and `TatkalTicket` extend `Ticket`; all custom exceptions extend `ReservationException`; `QueueMonitorThread extends Thread` in `TatkalSimulationRunner` | Flow / Simulation |
| Abstraction (abstract class and methods) | `abstract class Ticket` with abstract `getTicketType()` and `printTicketDetails()` | Flow |
| Polymorphism – overriding (runtime) | `GeneralTicket` / `TatkalTicket` override `getTicketType()` and `printTicketDetails()`. `ReservationService.bookTicket()` stores either one in a `Ticket` reference; `BookingManager` holds them as `Ticket`; `CancellationManager.cancelTicket()` calls `ticket.getTicketType()` | Flow |
| Polymorphism – overloading (compile time) | `FareCalculator.calculateFare(double,int)` and `calculateFare(double,int,boolean)` (called in `Application.handleCheckSeatAvailability()`, option 4); the three `User` constructors | Flow |
| Interfaces | User-defined interface `Reservable` (implemented by `ReservationService`) and nested `@FunctionalInterface TicketRule` (`BookingManager.TicketRule`). Also implements JDK interfaces: `Comparable<T>` (`Ticket`, `Train`), `Comparator<T>` (`TrainFareComparator`, `PassengerPriorityComparator`), `Runnable` (`BookingProducer`, `BookingConsumer`) | Flow / Simulation / Test |
| `static` members and constants | `PNRGenerator.generatePNR()` (static method, static counter); `FareCalculator` constants such as `TATKAL_SURCHARGE_PERCENT`; `DatabaseConnection` static connection; static utility methods in `BookingManager` and `FilePersistenceManager` | Flow |
| `instanceof` and casting | `ReservationService` / `CancellationManager` checking `TatkalTicket`; `SystemTestSuite` Scenarios 20/21; generics eliminated unsafe raw collection casts | Flow |
| Composition | `Train` owns `Route`, `TrainSchedule`, `SeatInventory`; `SeatInventory` owns `Seat` objects; `ReservationService` owns `CancellationManager` | Flow |
| Facade / loose coupling | `ReservationService` hides `TrainSearchManager`, `BookingManager`, `WaitingListManager`, `CancellationManager`, `FareCalculator` and `PNRGenerator` from `Application` and from consumer threads | Flow |
| Inner / nested classes | `ThreadLifecycleMonitor.demonstrateAllThreadStates()` anonymous `Runnable`; `TatkalSimulationRunner.QueueMonitorThread` static inner `Thread` subclass | Simulation / Test |
| Packages and access modifiers | 8 packages (`app`, `concurrency`, `database`, `exception`, `model`, `service`, `test`, `utility`); `private` fields, `public` methods | Flow |

---

## Lectures 6–9: Arrays, Strings and Wrapper classes

| Concept | Where it is implemented | Status |
|---|---|---|
| One-dimensional arrays | `String[] coachPrefixes` and `String[] berthTypes` in `SeatInventory.initializeSeats()`; `Route.intermediateStations` (`String[]`); `String[]` stop arrays in `Application.seedInitialData()` | Flow |
| Multidimensional (2D) array | `Seat[][] seatMatrix` in `SeatInventory`, filled with nested loops in `initializeSeats()`, searched in `allocateSeat()`, `releaseSeat()`, `getAvailableGeneralSeats()`, drawn in `displaySeatMatrix()` | Flow |
| String methods & immutability | `trim()`, `toUpperCase()`, `equals()`, `equalsIgnoreCase()`, `startsWith()` in `Application`, `InputHandler`, `Route.matches()`, `SeatInventory`, `CancellationManager`, `User.verifyPassword()` | Flow |
| Secure password hashing (`javax.crypto.SecretKeyFactory`, `PBEKeySpec`, `SecureRandom`, `Base64`, `MessageDigest.isEqual`) | `PasswordHasher.hash()` / `verify()` use PBKDF2WithHmacSHA256 with a random 16-byte salt per password; `User` stores only the hash; `UserDAO` saves and loads only the hash | Flow (register/login/admin) / Test (Scenarios 22, 28) |
| `compareTo()` on Strings | `Train.compareTo()` (compares `trainNumber`); `Ticket.compareTo()` (PNR as tie-breaker); `TrainFareComparator.compare()` (train name as tie-breaker); `PassengerPriorityComparator.compare()` (name as tie-breaker) | Flow |
| String formatting | `String.format(...)` in `Train.toString()`, `Passenger.toString()`, `Booking.toString()`, `GeneralTicket.printTicketDetails()`, `TatkalTicket.printTicketDetails()`, `PNRGenerator.generatePNR()` | Flow |
| `StringBuilder` | `Route.toString()`, `GeneralTicket.printTicketDetails()`, `TatkalTicket.printTicketDetails()` | Flow |
| `StringBuffer` | `SeatInventory.displaySeatMatrix()` (builds the seat matrix text shown in Admin option 6) | Flow |
| Wrapper classes | `Integer.parseInt()` and `Double.parseDouble()` in `InputHandler.readInt()` / `readDouble()` (with `NumberFormatException` handling); `Double.valueOf()` and `.doubleValue()` in `FareCalculator.calculateTotalFare()` | Flow |

---

## Lectures 10–12: Exception handling

| Concept | Where it is implemented | Status |
|---|---|---|
| Custom checked exception hierarchy | `ReservationException extends Exception`; subclasses `InvalidBookingException`, `InvalidPassengerException`, `SeatUnavailableException`, `TrainNotFoundException`, `InvalidCancellationException` | Flow |
| `throw` and `throws` | `ReservationService.validatePassenger()` throws `InvalidPassengerException`; `bookTicket()` throws `InvalidBookingException` / `TrainNotFoundException`; `CancellationManager.cancelTicket()` throws `InvalidCancellationException`; `TrainSearchManager.findTrainByNumber()` throws `TrainNotFoundException` | Flow |
| `try / catch / finally` | All five DAO classes close `PreparedStatement` and `ResultSet` in `finally`; `Application` handlers catch domain exceptions and print messages | Flow |
| Multi-catch | `Application.handleBookTicket()`: `catch (InvalidPassengerException \| InvalidBookingException \| SeatUnavailableException e)` | Flow |
| Exception propagation | `ReservationService.cancelTicket()` passes `InvalidCancellationException` from `CancellationManager` to `Application.handleCancelTicket()`; `CancellationManager` converts a missing train into `InvalidCancellationException` | Flow |
| Handling `NumberFormatException` | `InputHandler.readInt()` and `readDouble()` catch it and ask again | Flow / Test (Scenario 14) |
| Handling `SQLException` | All DAO classes; failures fall back to in-memory data | Flow |
| `InterruptedException` | `BookingProducer.run()`, `BookingConsumer.run()`, `BookingProcessor` methods, `TatkalSimulationRunner` | Demo |
| Note | `SeatUnavailableException` is declared and caught, but `bookTicket()` never throws it (a full train sends passengers to the waiting list). | Defined |

---

## Lectures 13–15: Console menu-driven application

| Concept | Where it is implemented | Status |
|---|---|---|
| Menu-driven console design | `Application.start()` (main loop and `switch`), `MenuManager.printMainMenu()` / `printAdminMenu()`, `handleAdminSection()` (nested admin loop) | Flow |
| Reading and validating console input | `InputHandler` (`java.util.Scanner` on `System.in`): `readString`, `readNonEmptyString`, `readInt(min,max)`, `readDouble`, `readYesNo` | Flow |
| Loops and decisions | `while (running)` main loop; `while (true)` re-prompt loops in `InputHandler`; `for` loops over passengers and seats; `switch` on menu choices | Flow |

---

## Lectures 16–19: Collections – List, Set, Iterator

| Concept | Where it is implemented | Status |
|---|---|---|
| `ArrayList` | `Ticket.passengerList`; `BookingRequest.passengerList`; return values of `TrainSearchManager.searchByRoute()`, `BookingManager.getBookingsByUser()`; `Application.handleBookTicket()` | Flow |
| `LinkedList` | `BookingProcessor.requestQueue` (the shared producer-consumer buffer) | Demo (option 11) |
| `HashSet` | `UserDAO.registeredUsernames` (unique usernames); `Route.stationCodeSet` | Flow |
| `LinkedHashSet` | `Route.orderedStations` (stations in route order); checked in Test Scenario 3 | Flow (built in `Route`), Test (read) |
| `TreeSet` | `PNRGenerator.issuedPnrs`; `BookingManager.allIssuedPnrs` (sorted unique PNRs) | Flow |
| `Iterator` | `GeneralTicket` / `TatkalTicket.printTicketDetails()`, `CancellationManager.cancelTicket()`, `BookingManager.getBookingsByUser()`, `Application.handleSearchTrains()`, `handleViewBookingHistory()`, `WaitingList.getSnapshot()` | Flow |
| `ListIterator` | `TrainSearchManager.displayAllTrains()` | Flow |

## Lectures 20–22: Collections – Map, Queue, Deque, PriorityQueue

| Concept | Where it is implemented | Status |
|---|---|---|
| `HashMap` | `TrainSearchManager.trainMap`; `WaitingListManager.waitingLists`; `BookingManager.bookingRecordMap`; in-memory maps in every DAO | Flow |
| `LinkedHashMap` | `BookingManager.pnrTicketMap` (tickets in booking order) | Flow |
| `TreeMap` | `TrainSearchManager.sortedTrainMap` (maintained in sorted train-number order and returned by `getAllTrainsSortedByNumber()`) | Flow |
| `Queue` | `BookingProcessor.requestQueue` used as a FIFO queue (`addLast`, `removeFirst`); waiting list FIFO behaviour | Demo / Flow |
| `Deque` / `ArrayDeque` | `WaitingList.waitingDeque`: `addLast()` in `addPassenger()`, `pollFirst()` in `pollNextPassenger()`; promotion path: `CancellationManager.promoteWaitingListPassengers()` then `WaitingListManager.promoteNextPassenger()` | Flow |
| `PriorityQueue<Passenger>` with a Comparator | `WaitingList.priorityWaitingQueue = new PriorityQueue<>(11, new PassengerPriorityComparator())`; passengers are inserted with `offer()` in `addPassenger()` and top-priority candidate is inspected via `peekPriorityPassenger()` in `WaitingListManager.displayWaitingList()` (menu option 9), while regular promotion is FIFO from `waitingDeque` | Flow (option 9) / Test (Scenario 7) |
| Collections utility methods | `Collections.sort()` (`TrainSearchManager.getAllTrainsSortedByFare()`), `Collections.min()` and `Collections.max()` (`TrainSearchManager.getCheapestTrain()` / `getCostliestTrain()` shown in `displayAllTrains()`) | Flow / Test (Scenario 16) |

---

## Lectures 23–25: Sorting – Comparable and Comparator

| Concept | Where it is implemented | Status |
|---|---|---|
| `Comparable` | `Train.compareTo()` (by train number) and `Ticket.compareTo()` (by booking timestamp, then PNR) used in `BookingManager.getActiveTickets()` (Admin option 4) and verified in Scenarios 16 & 25 | Flow / Test |
| `Comparator` | `TrainFareComparator` (by base fare, then name) used in `Collections.min`/`max` and `TrainSearchManager.getAllTrainsSortedByFare()`; `PassengerPriorityComparator` used by the waiting-list `PriorityQueue` | Flow / Test |
| `Collections.sort(list, comparator)` | `TrainSearchManager.getAllTrainsSortedByFare()` uses `Collections.sort(list, new TrainFareComparator())`, tested in Scenarios 16 & 25 | Flow / Test |
| Sorting of booking records | Tickets are sorted via `BookingManager.sortCopy()` (`Ticket.compareTo`); `Booking` records are sorted by fare descending in `BookingManager.getTopBookingsPage()` (Admin option 4) | Flow / Test |

---

## Lectures 26–27: Threads – basics

| Concept | Where it is implemented | Status |
|---|---|---|
| `Runnable` interface | `BookingProducer`, `BookingConsumer`; `ThreadLifecycleMonitor` | Simulation / Test |
| Extending `Thread` | `TatkalSimulationRunner.QueueMonitorThread` | Simulation |
| `start()` vs `run()` | `TatkalSimulationRunner.runSimulation()` calls `start()` on producer, consumer, and daemon monitor threads | Simulation |
| `sleep()` | `BookingProducer.run()`, `BookingConsumer.run()`, `QueueMonitorThread` in `TatkalSimulationRunner` | Simulation |
| `join()` | `TatkalSimulationRunner.runSimulation()` (joins producers and consumers) | Simulation |
| `interrupt()` | `TatkalSimulationRunner` interrupts `daemonMonitor`; producers and consumers restore interrupt flag on `InterruptedException` | Simulation |

## Lectures 28–29: Thread lifecycle, daemon threads, priorities

| Concept | Where it is implemented | Status |
|---|---|---|
| Thread states (NEW, RUNNABLE, BLOCKED, WAITING, TIMED_WAITING, TERMINATED) | `ThreadLifecycleMonitor.demonstrateAllThreadStates()` drives a worker thread through all states and verifies each via `getState()`; `printThreadState()` traces simulation threads | Simulation / Test (Scenario 15) |
| Daemon thread | `TatkalSimulationRunner.runSimulation()`: `QueueMonitorThread` uses `setDaemon(true)` and prints queue size and free Tatkal seats | Simulation |
| Thread priorities | `TatkalSimulationRunner`: Producer-A `Thread.MAX_PRIORITY` (10), Producer-B `Thread.NORM_PRIORITY` (5) | Simulation |
| Thread names | `new Thread(runnable, "Producer-A")` and `QueueMonitorThread("Daemon-Monitor", ...)` | Simulation |

## Lectures 30–31: Synchronization and race conditions

| Concept | Where it is implemented | Status |
|---|---|---|
| Race condition (problem) | Two threads could read the same free seat before either marks it booked. The project prevents this; it does **not** include a deliberately broken version | – |
| `synchronized` block with a private lock | `SeatInventory.allocateSeat()` (`synchronized (inventoryLock)`): finding a free seat and marking it booked is one atomic step | Flow / Demo |
| `synchronized` methods | `SeatInventory.releaseSeat()`, `getAvailable...Seats()`; `ReservationService.bookTicket()`; `CancellationManager.cancelTicket()`; `BookingManager`, `WaitingList`, `WaitingListManager`, `TrainSearchManager`; all DAO methods | Flow / Demo |
| `synchronized` on a static lock | `PNRGenerator.generatePNR()` uses `synchronized (pnrLock)` so concurrent calls cannot return the same PNR | Flow / Demo |
| Evidence that duplicate seats are prevented | Test Scenario 11 runs concurrent booking threads and checks every allocated seat number in a `HashSet` (no duplicates). Scenario 10 verifies that all submitted concurrent requests create exactly one booking record | Test |
| Caution | The line `Race Condition Check : No double bookings...` printed at the end of option 11 is a **fixed message** in `TatkalSimulationRunner`; it does not compute anything. The real check is Test Scenario 11 | – |

## Lectures 32–33: Inter-thread communication (wait / notify)

| Concept | Where it is implemented | Status |
|---|---|---|
| Guarded block (`while` loop around `wait()`) | `BookingProcessor.produce()`: `while (requestQueue.size() >= capacity && !isShutdown) wait();` and `consume()`: `while (requestQueue.isEmpty() && !isShutdown) wait();` | Demo / Test |
| `wait()` / `notifyAll()` | `produce()` and `consume()` call `notifyAll()` after changing the queue; `shutdown()` calls `notifyAll()` to release waiting consumers | Demo |
| `notify()` | `produceWithSingleNotification()` and `consumeWithSingleNotification()` | Test only (Scenario 15) |
| Producer–consumer | `BookingProducer` (2 threads) fills `BookingProcessor` (bounded buffer, capacity 4); `BookingConsumer` (2 threads) removes requests and calls `ReservationService.bookTicket()`; orchestrated by `TatkalSimulationRunner` (option 11) | Demo |
| `wait()` / `notify()` in the lifecycle demo | `ThreadLifecycleMonitor.demonstrateAllThreadStates()` puts a worker in WAITING with `monitorLock.wait()` and wakes it with `monitorLock.notify()` | Test (Scenario 15) |

---

## Lectures 34–42: JDBC, SQL, Statement, PreparedStatement & CRUD

| Concept | Where it is implemented | Status |
|---|---|---|
| JDBC driver loading | `DatabaseConnection` static block: tries `com.mysql.cj.jdbc.Driver` (MySQL) and `org.postgresql.Driver` (PostgreSQL) | Flow (in-memory fallback when driver JAR not on classpath) |
| JDBC URL & configuration | `DatabaseConnection.DEFAULT_URL` / `DEFAULT_USER` with environment overrides `IRCTC_DB_URL`, `IRCTC_DB_USER`, and required `IRCTC_DB_PASSWORD` (no hardcoded password) | Flow |
| `DriverManager` and `Connection` | `DatabaseConnection.getConnection()`, `closeConnection()`, `verifyLiveConnection()`, `printStartupStatus()` | Flow |
| `Statement` (`executeQuery`) | `TrainDAO.loadAllTrains()`, `TicketDAO.loadAllTickets()`, and `BookingDAO.findAllBookings()` execute `SELECT ...` using `Statement.executeQuery()` inside `try-with-resources` | Flow / Test (Scenario 24) |
| `PreparedStatement` with parameter binding | All DAOs (`UserDAO`, `TrainDAO`, `TicketDAO`, `PassengerDAO`, `BookingDAO`) bind parameters with `setString`, `setInt`, `setDouble`, `setLong` | Flow / Test |
| `ResultSet` & Java-object mapping | Cursor iteration (`while (rs.next())` / `if (rs.next())`) and typed getters mapped to `User`, `Train`, `Ticket`, `Passenger`, `Booking` | Flow / Test |
| Full CRUD (`INSERT`, `SELECT`, `UPDATE`, `DELETE`) | **Create**: `saveUser`, `saveTrain`, `saveTicket`, `savePassenger`, `saveBooking`; **Read**: `find...`, `loadAllTrains()`, `findAllBookings()`; **Update**: `TicketDAO.updateTicketStatus()`, `PassengerDAO.updatePassengerStatusAndSeat()`, `TrainDAO.updateTrainFare()`, `BookingDAO.updatePaymentStatusByPnr()`; **Delete**: `UserDAO.deleteUser()`, `TrainDAO.deleteTrain()` | Flow / Test (Scenarios 13, 17, 24) |
| Exception-safe resource handling | `try-with-resources` across DAO methods and `verifyLiveConnection()` ensures automatic closing of `Statement`, `PreparedStatement`, and `ResultSet` | Flow |
| Relational design | `sql/schema.sql`: 5 tables (`users`, `trains`, `tickets`, `passengers`, `bookings`) with PKs, `UNIQUE`, and FKs (`ON DELETE CASCADE` on `passengers.pnr`) | Schema / Verified Live |
| **What is verified** | Tested live on OpenJDK 21.0.13.1 + `lib/mysql-connector-j.jar` (8.4.0) against MariaDB 10.11.14 (`localhost:3306`): Scenario 13A passed (`31/31`), plus end-to-end registration, login, booking, PNR lookup across restarts, and cancellation (`CANCELLED`/`REFUNDED`) | Verified Live |

---

## Lectures 43–46: Lambda Expressions & Stream API

| Concept | Where it is implemented | Status |
|---|---|---|
| `@FunctionalInterface` & lambda syntax | `BookingManager.TicketRule` (`boolean matches(Ticket ticket)`), used with lambdas in `BookingManager.getActiveTickets()` and `Predicate<Train>` in `TrainSearchManager.filterTrains(t -> t.getBaseFare() <= maxFare)` (option 3) | Flow (options 3, 10) / Test (Scenario 25) |
| Method references | `Passenger::isSeniorCitizen`, `Passenger::getName`, `Ticket::getTotalFare`, `Booking::getTotalFare`, `System.out::println` in `BookingManager`, `TrainSearchManager`, and `Application` | Flow / Test (Scenario 25) |
| Stream creation & laziness | `trainMap.values().stream()`, `bookingRecordMap.values().stream()`, `getActiveTickets().stream()` in `TrainSearchManager` and `BookingManager` | Flow / Test |
| Intermediate & terminal operations | `filter()`, `map()`, `flatMap()`, `distinct()`, `sorted()`, `skip()`, `limit()`, `mapToDouble().sum()`, `collect(Collectors.toList())` across `TrainSearchManager` (`searchByRoute`, `getDistinctStationsServed`, `getTrainsByFarePage`) and `BookingManager` (`getActiveTickets`, `getTopBookingsPage`, `getDistinctSeniorPassengers`) | Flow (options 3, 10) / Test (Scenario 25) |

---

## Lectures 47–48: Generics

| Concept | Where it is implemented | Status |
|---|---|---|
| Parameterized collections & diamond operator (`<>`) | All `ArrayList<T>`, `LinkedList<T>`, `HashSet<T>`, `LinkedHashSet<T>`, `TreeSet<T>`, `HashMap<K,V>`, `LinkedHashMap<K,V>`, `TreeMap<K,V>`, `Deque<T>`, `PriorityQueue<T>` across all 8 packages | Flow / Test |
| Parameterized `Comparable<T>` & `Comparator<T>` | `Ticket implements Comparable<Ticket>`, `Train implements Comparable<Train>`, `TrainFareComparator implements Comparator<Train>`, `PassengerPriorityComparator implements Comparator<Passenger>` | Flow / Test |
| Generic method & bounded type | `BookingManager.<T extends Comparable<T>> sortCopy(List<T>)` | Flow (Admin option 4) / Test (Scenario 25) |
| Bounded wildcard | `BookingManager.sumTicketFares(List<? extends Ticket> tickets)` (upper-bounded wildcard supporting `GeneralTicket` and `TatkalTicket` lists) | Flow (Admin option 4) / Test (Scenario 25) |

---

## Lectures 49–54: File Handling, Streams & Collections Integration

| Concept | Where it is implemented | Status |
|---|---|---|
| Character streams (`FileWriter`, `BufferedWriter`, `FileReader`, `BufferedReader`) | `FilePersistenceManager.exportTicketToTextFile()`, `exportTrainsToCsv()`, `importTrainsFromCsv()`, `exportBookingsToCsv()` with `try-with-resources` | Flow (option 12) / Test (Scenarios 26, 27) |
| Byte streams (`FileInputStream`, `FileOutputStream`) | `FilePersistenceManager.copyFileWithByteStreams()` copies exported ERS receipt files byte-by-byte into `_backup.dat` files | Flow (option 12) / Test (Scenario 26) |
| `StreamTokenizer` | `FilePersistenceManager.parseStationsWithStreamTokenizer()` tokenizes `TT_WORD` and `TT_NUMBER` tokens from `stations.txt` into `Station` objects | Flow (option 12) / Test (Scenario 26) |
| CSV + Collections validation & integration | `FilePersistenceManager.importTrainsFromCsv()` parses RFC-4180 style CSV (`parseCsv`: quoted fields, commas inside quotes, `""` escapes, multi-line fields), validates column count (13 fields), numeric ranges and `HH:mm` times, skips malformed rows, and loads valid `Train` objects into `TrainSearchManager` and `TrainDAO` | Flow (option 12) / Test (Scenarios 27, 29, 30) |

---

## Lectures 55–60: Project Integration, Testing & Documentation

| Concept | Where it is implemented | Status |
|---|---|---|
| End-to-end console integration | 13-option main menu (`MenuManager`, `Application`) connecting registration, search + fare filtering, booking, waiting list, cancellation, admin CRUD + revenue summary, multithreaded simulation, JDBC, and File/CSV I/O (12) | Flow |
| Modularization & refactoring | Clean 8-package separation (`app`, `model`, `service`, `concurrency`, `database`, `exception`, `utility`, `test`), zero compiler warnings under `javac -Xlint:all` | Flow |
| Automated testing & documentation | `SystemTestSuite` (30 scenarios + live Scenario 13A = 31 checks with a live DB; 30 + 1 skipped offline) + Markdown documentation set (`README.md`, `documentation/*.md`) | Test |
