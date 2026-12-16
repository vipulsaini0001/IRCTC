# Testing and Progress Report

**Project:** IRCTC Tatkal Railway Reservation Simulator (Programming in Java, 25CSE0202)

All results in this report come from commands that were **actually run** on the project source in this ZIP. Nothing here is copied from another project or invented.

---

## 1. Test environment

| Item | Value |
|---|---|
| Java | OpenJDK `21.0.13.1` LTS (`javac` and `java` from JDK 21) |
| Operating system | Linux (container environment) |
| Build method | `javac -Xlint:all` (no Maven, no Gradle) |
| Source size | 49 `.java` source files (48 classes + 1 top-level interface `Reservable`) across 8 packages |
| Third-party frameworks | None |
| JDBC driver JAR | Included: `lib/mysql-connector-j.jar` (MySQL Connector/J 8.4.0) |
| Live SQL server tested | MariaDB `10.11.14` (MySQL-protocol compatible) on `localhost:3306`. Oracle MySQL Server was **not** tested. |

## 2. Compilation result

```bash
mkdir -p out
javac -Xlint:all -d out -cp "lib/*" -sourcepath src src/com/irctc/app/Main.java src/com/irctc/test/SystemTestSuite.java
```
**Result:** exit code 0; all 49 source files compile cleanly under **JDK 21 LTS** with **0 errors and 0 compiler warnings** (`-Xlint:all`).

## 3. Automated test suite result

The suite is run in two modes. The only difference is Scenario 13A, which needs a real database.

| Mode | Command | Checks run | Passed | Failed | Skipped |
|---|---|---|---|---|---|
| **Live MariaDB** (server running, `IRCTC_DB_PASSWORD` set) | `IRCTC_DB_PASSWORD=... java -cp "out:lib/*" com.irctc.test.SystemTestSuite` | 31 | **31** | **0** | **0** |
| **No database** (offline in-memory fallback) | `java -cp "out:lib/*" com.irctc.test.SystemTestSuite` | 30 | **30** | **0** | **1** (Scenario 13A) |

Both runs were executed on this ZIP's final source. Final lines of the live run:
```
Total Checks Executed        : 31
Tests Passed                 : 31
Tests Failed                 : 0
Tests Skipped (not run)      : 0
Final Result                 : ALL VERIFIED SCENARIOS PASSED!
```
Final lines of the offline run (13A printed as `[SKIP] ... database unreachable; NOT counted as passed`):
```
Total Checks Executed        : 30
Tests Passed                 : 30
Tests Failed                 : 0
Tests Skipped (not run)      : 1
```

Counting rule: there are **30 numbered scenarios**. Scenario 13 has two parts: **13A** (live JDBC connection; PASS only on a real connection, otherwise SKIP) and **13B** (in-memory/DAO repository check, always run). Earlier versions of this report said "28/28"; that figure covered 27 scenarios + 13A, before the hashing and CSV scenarios (28-30) were added.

**Not covered by automated tests:** the interactive console menus (`Application`) and the live-database paths of the booking, cancellation and waiting-list services. The suite exercises those services in memory and the DAOs (`TrainDAO`, `TicketDAO`, `PassengerDAO`, `BookingDAO`, `UserDAO`) against the live DB in Scenarios 13, 17 and 24. The menus were checked by hand (section 4).

### 3.1 Scenario-by-scenario results

| # | What is checked (real assertion) | Result |
|---|---|---|
| 1 | `User` and `Admin` roles are saved, found again by username (preserving `Admin` subclass), email matches, and uniqueness is tracked in `HashSet` | PASS |
| 2 | `validatePassenger` throws `InvalidPassengerException` for a blank name, a negative age and gender `X` | PASS |
| 3 | `searchByRoute("NDLS","MMCT")` returns exactly train 12952; `Route` station sets are correct | PASS |
| 4 | `findTrainByNumber("99999")` throws `TrainNotFoundException` | PASS |
| 5 | A booking returns status `CONFIRMED`, a 10-character PNR, an allocated seat, and the free-seat count drops by 1 | PASS |
| 6 | With 0 seats left, `allocateSeat` returns `null` | PASS |
| 7 | When seats are full, the passenger goes to the waiting list (count 1); `Deque` and `PriorityQueue` contents are checked | PASS |
| 8 | Cancelling a ticket: refund is greater than 0, ticket and passenger become `CANCELLED`, seat reset to `NONE`, free seats increase by 1 | PASS |
| 9 | After a cancellation a waiting-list passenger is promoted and receives a seat | PASS |
| 10 | Concurrent booking threads all finish and all requests are accounted for | PASS |
| 11 | Concurrent bookings: every allocated seat number is put in a `HashSet`; no duplicates (4 unique seats, 0 duplicates) | PASS |
| 12 | A non-existent PNR gives `null` on lookup and `InvalidCancellationException` on cancel | PASS |
| 13A | Live JDBC `DriverManager.getConnection()` check against `irctc_db` | PASS with live DB; **SKIP** (not counted as passed) without a DB |
| 13 (13B) | UserDAO save/lookup/HashSet uniqueness verified against DB / fallback | PASS |
| 14 | `Integer.parseInt("INVALID_CHOICE")` throws `NumberFormatException`, and boundary comparison (1–13) detects out-of-range inputs | PASS |
| 15 | A worker thread is observed in NEW, BLOCKED, WAITING, TIMED_WAITING and TERMINATED; `notify()` hand-off between two threads works | PASS |
| 16 | `TrainSearchManager` sorting by `Comparable<Train>`, `TrainFareComparator`, and `Collections.min`/`max` verified | PASS |
| 17 | `UserDAO.deleteUser()` deletes inserted user and returns false for missing user | PASS (runs on the live DB when connected, otherwise on the in-memory fallback) |
| 18 | Cancelled waitlisted passenger is NEVER promoted accidentally (WL-1 cancelled, confirmed ticket cancelled, WL-2 promoted, WL-1 stays CANCELLED) | PASS |
| 19 | Multi-passenger booking cancellation: 2 seats released, multiple waitlisted passengers promoted in order, ticket status updated | PASS |
| 20 | User-defined interface (`Reservable`) contract, polymorphism and abstraction verified | PASS |
| 21 | Tatkal surcharge displayed matches the distance-adjusted fare calculation | PASS |
| 22 | User login authentication (`UserDAO.authenticate` valid/wrong/unknown) and booking history (`getUserBookings`) verified | PASS |
| 23 | 100 rapid `PNRGenerator.generatePNR()` calls produced 100 distinct 10-digit PNRs | PASS |
| 24 | `TrainDAO`, `TicketDAO`, `PassengerDAO` & `BookingDAO` full CRUD lifecycle (`INSERT`, `SELECT`/hydration, `UPDATE`, `DELETE`) verified | PASS |
| 25 | Lambdas, `@FunctionalInterface TicketRule`, Stream API (`filter`, `map`, `distinct`, `sorted`, `skip`, `limit`), `Ticket.compareTo()`, `TrainFareComparator`, and bounded wildcard (`List<? extends Ticket>`) in `BookingManager` & `TrainSearchManager` verified | PASS |
| 26 | `FileWriter` ERS receipt export, `FileInputStream`/`FileOutputStream` byte backup copy, and `StreamTokenizer` station parsing verified | PASS |
| 27 | CSV Collections export/import with 13-column and numeric/fare validation verified (valid row imported, invalid rows skipped) | PASS |
| 28 | **Password hashing:** `PasswordHasher` output has the `PBKDF2WithHmacSHA256$iterations$salt$hash` format; the same password gives two different hashes (random salt); the plain password is not inside the hash; correct password verifies; wrong, empty, `null`, plain-text-as-hash and malformed-hash inputs are rejected; `User` keeps only the hash and `toString()` does not show it; `UserDAO` save/find/`authenticate` work with hashes | PASS |
| 29 | **CSV parser:** quoted field with a comma, `""` escaped quote, multi-line quoted field (record starts on the right line), UTF-8 BOM removed, junk after a closing quote flagged, unterminated quote flagged, empty/`null` input, and `escapeCsv()` rules | PASS |
| 30 | **CSV round-trip:** a train named `ROYAL, "GRAND" EXPRESS` with days `MON, WED, FRI` is exported and re-imported unchanged; a hand-written quoted row with old `;` day style imports; bad time (`6am`), tatkal % 150, non-numeric distance and an unterminated quote are each skipped; a missing file returns 0 without crashing | PASS |

### 3.2 Coverage against the required test areas

| Required area | Covered by | Notes |
|---|---|---|
| User registration & login, password security | Scenarios 1, 22, 28 | Covered (`UserDAO.saveUser`, `authenticate`, `HashSet` uniqueness, PBKDF2 hashing) |
| Train search & Streams | Scenarios 3, 16, 25 | Covered (`searchByRoute`, `filterTrains`, `getDistinctStationsServed`, `getTrainsByFarePage`) |
| Seat availability | Scenarios 5, 6 | Covered through allocation and release |
| Successful & Tatkal booking | Scenarios 5, 21 | Covered |
| Waiting-list booking & promotion | Scenarios 7, 9, 18, 19 | Covered |
| Cancellation | Scenarios 8, 18, 19 | Covered |
| Unique PNR generation | Scenarios 5, 23 | Covered (`100/100` unique 10-digit PNRs verified) |
| Concurrent booking requests & duplicate seat prevention | Scenarios 10, 11 | Covered |
| Invalid input and custom exceptions | Scenarios 2, 4, 12, 14 | Covered |
| Thread lifecycle & Producer–consumer coordination | Scenarios 10, 11, 15 | Covered |
| JDBC DAO CRUD & live SQL connection | Scenarios 13, 13A, 17, 24 | Passed against live MariaDB 10.11.14 (`mysql-connector-j.jar`); 13A is skipped when no DB is running |
| Booking history | Scenario 22 | Covered |
| Generics, Lambdas & Streams | Scenario 25 | Covered |
| File I/O, Byte Streams, `StreamTokenizer` & CSV (quotes, escapes, validation) | Scenarios 26, 27, 29, 30 | Covered |

## 4. Manual verification of application behaviour

Run by feeding the real console menu (`com.irctc.app.Main`) from a script, under OpenJDK `21.0.13.1` with live MariaDB `10.11.14`. Only what was actually run is listed.

| Check | Observed |
|---|---|
| Option 1 (register `e2e`, password `MyPass#99`) | `Registration successful`; row in `users` has a `PBKDF2WithHmacSHA256$210000$...` value (97 characters), not the password |
| Option 5 (General booking, train `12952`, 1 passenger) | Booking succeeded; `tickets` row `CONFIRMED` (Rs. 2650), `bookings` row `SUCCESS` |
| Restart JVM, Option 2 with wrong password | `Authentication Failed` |
| Restart JVM, Option 2 with correct password | `Welcome back, E2E User!` |
| Option 6 (view ticket by PNR after restart) | Ticket and passenger reloaded from the DB with status `CONFIRMED`, seat `S2-1` |
| Option 8 (cancel PNR) | `Ticket ... cancelled`, refund Rs. 2120.00; `tickets` and `passengers` rows `CANCELLED`, `bookings.payment_status` `REFUNDED` |
| Option 7 (booking history) | Showed the booking with status `REFUNDED` |
| Option 12 -> 2 (export trains CSV) | `exports/trains.csv` written; train `22436` days field is `"TUE, WED, FRI, SAT, SUN"` (quoted) |
| Legacy upgrade: a plain-text `admin` / `admin123` row inserted by hand, then loaded through `UserDAO` | Login with `admin123` succeeded, wrong password failed, row was rewritten as a PBKDF2 hash |

**Not re-run for this report:** Admin menu (Option 10) views, the Tatkal simulation (Option 11) from the console, and the waiting-list menu (Option 9). The waiting-list and concurrency logic is covered by Scenarios 7, 9, 10, 11, 18 and 19, which run in memory.

## 5. JDBC status (stated plainly)

| Item | Status |
|---|---|
| JDBC code uses `java.sql` (`DriverManager`, `Connection`, `Statement`, `PreparedStatement`, `ResultSet`, `try-with-resources`, `SQLException`) | Reviewed in source |
| All queries that take values use `PreparedStatement` with `?` placeholders | Yes. The only `Statement` is a constant `SELECT` with no user input (`BookingDAO.findAllBookings`) |
| Resources are closed | Statements and result sets use `try-with-resources`. The shared `Connection` is a singleton owned by `DatabaseConnection` and closed at exit |
| SQL errors | Each DAO catches `SQLException`, prints a `[JDBC ... DAO]` message and returns `false`/`null`/empty list (it does not crash the menu) |
| MySQL Connector/J driver JAR | Included at `lib/mysql-connector-j.jar` (8.4.0) |
| `sql/schema.sql` execution | Executed on live MariaDB `10.11.14`: 5 tables and 3 trains created |
| Live registration, login, booking, PNR lookup after restart, cancellation/refund | **Executed and worked** against live MariaDB `10.11.14` (section 4) |
| Live DAO CRUD (users, trains, tickets, passengers, bookings) | **Passed** in Scenarios 13, 17, 24 against live MariaDB |
| Waiting-list operations with MySQL | Waiting-list logic runs in memory (Scenarios 7, 9, 18, 19). Persisted passenger rows with `WAITING_LIST` status are reloaded by `Application` at start-up; that reload path was not exercised by a dedicated live test |
| Oracle MySQL 8.x/9.x standalone server | **Not tested.** Standard SQL and Connector/J are used, so it should work, but this is unverified |
| Known gap | The `trains` table has no columns for operating days, coaches or route stops, so a train reloaded from the DB gets default values for them |

## 6. Known issues and review resolutions

| ID | Issue | Resolution Status | Details |
|---|---|---|---|
| K1 | **Cancelling a ticket that contains a waiting-list passenger previously could promote that passenger.** | **FIXED & VERIFIED** | In `CancellationManager.cancelTicket()`, waitlisted passengers on cancelled tickets are immediately removed from the waiting list. Furthermore, `promoteWaitingListPassengers()` explicitly guards against and skips any passenger whose status is `CANCELLED`. Validated in Test Scenario 18 (strict cancellation edge case) and Scenario 19 (multi-passenger promotion). |
| K2 | **Promoted passengers always get a General-quota seat**, even when the original booking was Tatkal (`CancellationManager` calls `allocateSeat(..., false, ...)`) | Expected design simplification | Matches simplified course model of general quota seat release. |
| K3 | **Printed Tatkal surcharge did not use the same distance-adjusted base fare as the total** | **FIXED & VERIFIED** | Ticket surcharge now uses the same adjusted base fare and per-passenger minimum as `FareCalculator`. Verified in Scenario 21. |
| K4 | **`BookingDAO` is instantiated but not called by the application booking flow** | **FIXED & VERIFIED** | `Application` now calls `bookingDAO.saveBooking()`, `bookingDAO.updatePaymentStatusByPnr(..., "REFUNDED")`, and `bookingDAO.findBookingsByUserId()`. `TrainDAO` also adds `Statement.executeQuery()`, `updateTrainFare()`, and `deleteTrain()`. Verified in Scenario 24 (DAO CRUD lifecycle). |
| K5 | In-memory collections state lifecycle | Addressed with JDBC + CSV | Data persists across restarts via MySQL/MariaDB JDBC DAOs, while Option 12 provides local CSV export/import. |
| K6 | Fixed banner message vs test verification | Addressed | Automated Test Scenario 11 strictly verifies race-condition prevention using `HashSet` uniqueness. |
| K7 | Standalone demo menu bloat | **FIXED & VERIFIED** | Removed 5 standalone demo menu options and classes (`StringPoolDemo`, `ConcurrencyConceptsDemo`, `ReservationAnalytics`, `printDatabaseDiagnostics`, `demonstrateCollectionsUtilities`); Streams, Lambdas, Generics, and `Collections.min/max/sort` now run directly inside real Train Search, Seat Availability, and Admin Booking workflows. |
| K8 | Classroom simulator validation scope | Documented | `InputHandler` enforces required types, boundaries, and domain constraints; CSV import validates the 13-column schema, numeric bounds, `HH:mm` times and quoting. |
| K9 | **User-defined interface requirement** | **FIXED & VERIFIED** | User-defined interface `Reservable` (`com.irctc.service`) implemented by `ReservationService`, plus `@FunctionalInterface TicketRule` in `BookingManager`. Verified in Scenarios 20 & 25. |
| K12 | **Passwords were stored as plain text** | **FIXED & VERIFIED** | `PasswordHasher` (PBKDF2WithHmacSHA256, 210,000 iterations, random 16-byte salt per password, constant-time compare). `User` keeps only the hash; `UserDAO` saves/loads only the hash and upgrades legacy plain-text rows on first load. Verified in Scenarios 22 and 28 and on the live DB (section 4). |
| K13 | **CSV import used `split(",")` and export removed commas from names** | **FIXED & VERIFIED** | New RFC-4180 style parser and escaping in `FilePersistenceManager` (quoted fields, commas, `""`, multi-line, BOM). Verified in Scenarios 27, 29, 30. |
| K14 | **Test summary could not show skipped tests; 13A printed no result when offline** | **FIXED & VERIFIED** | Summary now prints Passed / Failed / Skipped separately; 13A is `[SKIP]` without a DB. |
| K10 | **Booking IDs based only on the current millisecond could collide under concurrent requests** | **FIXED & VERIFIED** | Booking IDs use the unique PNR (`BK-` + PNR). Scenario 10 checks all six concurrent requests are recorded. |
| K11 | **Consumer shutdown could interrupt queued work during concurrent simulation** | **FIXED & VERIFIED** | After producers finish, `processor.shutdown()` lets consumers drain the queue cleanly before joining. |

## 7. Development milestones and project status

This table lists the build order of the project's layers and their current status. It does not refer to dates or commits.

| Milestone | Status |
|---|---|
| Core model classes (`User`, `Train`, `Route`, `Seat`, `SeatInventory`, tickets, `Passenger`, `Booking`, `Station`) | Done |
| Custom exception hierarchy | Done |
| Service layer (`Reservable`, `ReservationService`, `BookingManager`, `CancellationManager`, `TrainSearchManager`, `WaitingList`, `WaitingListManager`) | Done |
| JDBC DAOs (`Statement`, `PreparedStatement`, `ResultSet`, `try-with-resources`, CRUD) and `sql/schema.sql` | Done & verified live on MariaDB 10.11.14 |
| Multithreading: producer–consumer, `QueueMonitorThread`, lifecycle monitor | Done |
| File/Byte/CSV/`StreamTokenizer` handling in `FilePersistenceManager` | Done |
| Console menus (1–13), `InputHandler`, `Application`, `MenuManager` | Done |
| `SystemTestSuite` (30 scenarios + live check 13A: 31/31 live, 30 pass + 1 skip offline) | Done |
| Project documentation in `README.md` and `documentation/*.md` | Done |
| Reliability/polish pass: exception chaining, `Iterator.remove()` housekeeping utility, multi-catch example, doc corrections | Done |

### Completed work
- 49 Java source files (48 classes + 1 top-level interface `Reservable`) in 8 packages, 100% console-based, zero external frameworks, zero compiler warnings (`javac -Xlint:all` on JDK 21 LTS).
- Full Lectures 1–60 syllabus coverage integrated into the actual IRCTC reservation workflows (no standalone demo menus).
- Automated checks: 30 scenarios + live JDBC Scenario 13A. Live DB: 31 passed, 0 failed, 0 skipped. No DB: 30 passed, 0 failed, 1 skipped.

### Notes for local submission
- Before the viva, capture local terminal screenshots (menu 1–13, Tatkal simulation, Admin Menu "Purge Empty Waiting Lists", `SystemTestSuite` summary, and MySQL query output) to keep alongside this report as test evidence.
