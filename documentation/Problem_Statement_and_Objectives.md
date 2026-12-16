# Problem Statement and Objectives

**Project:** IRCTC Tatkal Railway Reservation Simulator
**Course:** Programming in Java (25CSE0202), Project-Based Evaluation
**Type:** Console-based Core Java application (Java standard library only)

> This project is an **educational simulator**. It is not connected to the real IRCTC system, uses no real payment, and does not store real passenger data.

**Project Team**

| Team Member | Name | Roll Number |
|---|---|---|
| 1 | Latika | 2510993093 |
| 2 | Vipul Saini | 2510993172 |
| 3 | Chirag | 2510993814 |

**Section:** G-15

---

## 1. Problem Statement  *(Rubric Component 1 – 3 marks)*

### 1.1 The problem
Online railway ticket booking looks simple but hides several hard problems. During a Tatkal (last-minute quota) rush, many passengers try to book the same few seats at the same instant. A naive program can:

1. give the **same seat to two passengers** (a race condition);
2. lose track of who is waiting when seats run out;
3. fail to **re-use cancelled seats** for people on the waiting list;
4. produce **duplicate or invalid PNR numbers**;
5. crash on **invalid input** instead of reporting a clear error.

Students learning Java usually study threads, collections, exceptions and JDBC as separate topics. This project asks: *can these topics be combined into one realistic, working system that solves the problems above?*

### 1.2 Need being addressed
| Need | How the project addresses it |
|---|---|
| Safe booking when many users act at once | Seat allocation is done inside a `synchronized` block (`SeatInventory.allocateSeat`), and booking runs through a `synchronized` method (`ReservationService.bookTicket`). |
| Fair handling when seats are full | Passengers are placed on a waiting list (`WaitingList`, built on `Deque` and `PriorityQueue`) and are promoted when a ticket is cancelled. |
| Unique ticket identification | `PNRGenerator` issues 10-digit PNRs and records them in a `TreeSet` to avoid repeats. |
| Reliable behaviour on bad input | `InputHandler` validates numbers and blank fields; `ReservationService.validatePassenger` throws custom exceptions. |
| Data storage design | JDBC DAO classes and a relational schema (`sql/schema.sql`) with an in-memory fallback when no database is available. |
| A single project that shows the whole Java course | Each major course topic has at least one working class (see `Java_Concepts_Mapping.md`). |

### 1.3 Intended users and application context
- **Passenger (console user):** registers, logs in, searches trains, books General or Tatkal tickets, views tickets by PNR, views booking history, cancels tickets, and views the waiting list.
- **Administrator:** logs in with an admin account, adds trains, updates fares, views all booking records, waiting lists and seat matrices.
- **Student / evaluator:** runs the concurrent Tatkal rush simulation and the automated test suite.
- **Context:** a college Java project run in a terminal on any computer with JDK 21 LTS and optional MySQL/MariaDB (`lib/mysql-connector-j.jar`). No GUI or external framework is needed.

### 1.4 Relevance and feasibility
- **Relevant:** railway reservation is a familiar real-world domain, and the Tatkal rush is a natural example of concurrency and synchronization.
- **Feasible:** it uses Core Java plus only the standard MySQL Connector/J JDBC driver (`lib/mysql-connector-j.jar`). Everything runs in the console, with an automatic in-memory fallback when no database server is available.
- **Scoped for a course project:** features such as real payment, real train timetables or a web interface are deliberately left out (see Section 3).

---

## 2. Project Objectives  *(Rubric Component 2 – 2 marks)*

Each objective is stated so that it can be checked. The "How to verify" column points to something you can run.

| # | Objective | Measure / target | How to verify |
|---|---|---|---|
| O1 | Provide a menu-driven console application for passengers and admins | 13 main-menu options, 7 admin-menu options | Run `com.irctc.app.Main` |
| O2 | Allow registration, login and train search | Search finds trains by route with optional max-fare filter | Menu options 1, 2, 3; Test Scenarios 3, 22, 25 |
| O3 | Book General and Tatkal tickets with seat allocation | Confirmed passengers receive a seat number; Tatkal needs ID proof | Menu option 5; Test Scenarios 5, 21 |
| O4 | Use a waiting list when seats run out, and promote on cancellation | Waiting passengers get status `WL-n`, then `CONFIRMED (PROMOTED)` | Menu options 5, 8, 9; Test Scenarios 7, 9, 18, 19 |
| O5 | Never allocate the same seat to two passengers, even with concurrent requests | 0 duplicate seats in the concurrent test | Menu option 11; Test Scenarios 10, 11 |
| O6 | Generate unique 10-digit PNRs | Every ticket has its own distinct 10-digit PNR | Menu option 5; Test Scenario 23 |
| O7 | Reject invalid input with clear messages and custom exceptions | Invalid gender, age, PNR, train number, or malformed CSV rows reported safely | Test Scenarios 2, 4, 12, 14, 27 |
| O8 | Demonstrate all Java course topics (Lectures 1–60) in working code | 49 Java source files (48 classes + 1 top-level interface `Reservable`) in 8 packages, zero external frameworks | `Java_Concepts_Mapping.md`; compile with `javac -Xlint:all` |
| O9 | Provide a JDBC layer and relational schema | 5 tables (users, trains, tickets, passengers, bookings) with primary and foreign keys | `sql/schema.sql`; DAO classes in `com.irctc.database`; Test Scenarios 13, 13A, 17, 24 |
| O10 | Verify behaviour with an automated test suite that checks real results | 31 checks with a live DB (30 numbered scenarios + Scenario 13A live DB check); 30 + 1 skipped offline | `java -cp "out:lib/mysql-connector-j.jar" com.irctc.test.SystemTestSuite` |

Result of O10 in the verified environment: **31 of 31 checks passed with a live DB (30 passed + 1 skipped when offline)** (see `Testing_Report.md`).

---

## 3. Project Scope

### 3.1 In scope (implemented)
- Passenger registration and login; admin login with a pre-seeded admin account.
- Three pre-loaded trains: 12952 Mumbai Rajdhani, 22436 Vande Bharat, 12002 Bhopal Shatabdi.
- Train search by route, seat availability, sorted train listing, admin add-train and fare update.
- General and Tatkal booking with 1 to 4 passengers per ticket; fare calculation with Tatkal surcharge and a senior-citizen concession (General quota only).
- Waiting list, cancellation with refund calculation, and waiting-list promotion.
- Booking history per user, and ticket lookup by PNR.
- Multi-threaded Tatkal rush simulation using the producer-consumer pattern (`Runnable` workers + `Thread` daemon monitor + `ThreadLifecycleMonitor`).
- Stream API, Lambda Expressions, and Generics integrated directly into train search (`TrainSearchManager`) and admin booking summaries (`BookingManager`).
- File I/O persistence (`FilePersistenceManager`): ERS text receipts, byte-stream backups, CSV train/booking export & validated CSV import, and `StreamTokenizer` station parsing.
- JDBC layer with `Statement`, `PreparedStatement`, `ResultSet`, `try-with-resources`, full CRUD across DAOs, and an in-memory fallback.

### 3.2 Major use cases

| ID | Use case | Actor | Menu path |
|---|---|---|---|
| UC1 | Register a new passenger | Passenger | Main 1 |
| UC2 | Log in | Passenger | Main 2 |
| UC3 | Search trains by route & optional max-fare filter | Anyone | Main 3 |
| UC4 | Check seat availability & estimated single-seat fares | Anyone | Main 4 |
| UC5 | Book a General or Tatkal ticket | Passenger / guest | Main 5 |
| UC6 | View ticket using PNR | Anyone | Main 6 |
| UC7 | View booking history | Passenger | Main 7 |
| UC8 | Cancel a ticket and receive a refund amount | Passenger | Main 8 |
| UC9 | View the waiting list of a train | Anyone | Main 9 |
| UC10 | Admin: add train, update fare, view all bookings & active revenue summary, waiting list, seat matrix | Admin | Main 10, then 1 to 6 |
| UC11 | Run the concurrent Tatkal rush simulation | Student / evaluator | Main 11 |
| UC12 | Export ticket receipts, byte backups, CSV data, or parse stations (`StreamTokenizer`) | Student / evaluator | Main 12 |

Booking and viewing a ticket do not require login. A guest booking is recorded under the user name `GUEST`.

### 3.3 Expected outputs
- Console menus and prompts; train tables with fare range summary; seat availability counts.
- An Electronic Reservation Slip (ERS) with PNR, train, date, status, fare and a per-passenger table of seat or waiting-list status.
- Booking history lines (booking ID, PNR, user, train, date, fare, payment status) and Admin active-revenue summary.
- Cancellation message with the refund amount and any promotion alert.
- Simulation trace showing thread states, producer and consumer messages, and final seat and waiting-list counts.
- Test suite report with `[PASS]` / `[FAIL]` per scenario and a final summary.

---

## 4. Boundaries and Limitations (honest statement)

### 4.1 Features that are simulated, not real
- **Payment:** there is no payment gateway. Each booking record is created with payment status `SUCCESS` and a generated transaction reference.
- **Tatkal time window:** the ticket only prints a label ("10:00 AM (Tatkal Window)"). The program does not check the real clock or block bookings outside the window.
- **ID proof:** the Tatkal ID type and number are stored and printed but are not validated.
- **Refund:** a fixed percentage of the total fare (80% General, 50% Tatkal) is returned as a number on the console. No money is moved.
- **Train data:** the three trains and their fares are sample data seeded in code, not real timetables.

### 4.2 Technical limitations
- **Persistence:** Live MySQL/MariaDB persistence via JDBC DAOs (`UserDAO`, `TrainDAO`, `TicketDAO`, `PassengerDAO`, `BookingDAO`) persists users, trains, tickets, passengers, and bookings across restarts when `IRCTC_DB_PASSWORD` and `lib/mysql-connector-j.jar` are configured (verified live on MariaDB 10.11.14); CSV export/import (Option 12) also persists local data, and in-memory collections serve as an offline fallback.
- **Configuration:** Connection defaults are in `DatabaseConnection.java` and overridden cleanly via `IRCTC_DB_URL`, `IRCTC_DB_USER`, and `IRCTC_DB_PASSWORD` (no hardcoded password).
- **No strict regex validation** on journey date, email or phone number beyond non-empty/numeric checks.
- **Passwords** are stored only as salted PBKDF2WithHmacSHA256 hashes (`PasswordHasher`). There is still no password-strength policy, lockout or password-reset flow.

### 4.3 Deliberately out of scope
GUI, web or mobile interface, networking/sockets, real payment gateways, QR code image generation, third-party frameworks (Maven/Spring/JUnit), and non-console UI.
