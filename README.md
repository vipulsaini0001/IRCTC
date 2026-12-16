# IRCTC Tatkal Railway Reservation Simulator

A **console-based Core Java** project for *Programming in Java (25CSE0202)*. It simulates railway ticket booking, including the Tatkal rush where many passengers compete for the same seats. It combines OOP, strings and arrays, exceptions, the Collections Framework, sorting, multithreading and synchronization, and JDBC in one application.

> This is an educational simulator. It is not connected to the real IRCTC and has no real payment.

**Project Team**

| Team Member | Name | Roll Number |
|---|---|---|
| 1 | Latika | 2510993093 |
| 2 | Vipul Saini | 2510993172 |
| 3 | Chirag | 2510993814 |

**Section:** G-15

---

## 1. Highlights (all verified in the source and by running it)

- **49 Java source files (48 classes + 1 top-level interface `Reservable`, plus nested `@FunctionalInterface TicketRule`)** in 8 packages; 100% console-based; **zero third-party frameworks**; no Maven or Gradle.
- Register, login, search trains by route & fare filter, check seats with single-seat fare estimates, book General or Tatkal tickets (1 to 4 passengers), view ticket by PNR, booking history, cancel with refund, waiting list with promotion.
- Admin menu: add train, update fare (synced to `TrainDAO`), **view all booking records directly from MySQL `bookings` table** with active revenue summary (Option 4), waiting list, and seat matrix.
- Thread-safe seat allocation (`synchronized`) and a producer–consumer Tatkal rush simulation (`wait()` / `notifyAll()`, `Thread` subclass daemon monitor, and `Runnable` workers).
- Integrated Streams, Lambdas, Generics, `Collections.min/max/sort`, and File Import/Export & Ticket Backup (CSV, Byte Streams & `StreamTokenizer`) directly in reservation and admin workflows.
- JDBC layer (`java.sql`, `Statement`, `PreparedStatement`, `ResultSet`, `try-with-resources`) with bundled `lib/mysql-connector-j.jar` (v8.4.0), full CRUD across DAOs (`UserDAO`, `TrainDAO`, `TicketDAO`, `PassengerDAO`, `BookingDAO`), and relational schema in `sql/schema.sql`.
- **Secure passwords:** only salted PBKDF2WithHmacSHA256 hashes are stored or compared (`PasswordHasher`); no plain-text password is stored or printed.
- **RFC-4180 style CSV handling:** quoted fields, commas inside quotes, escaped quotes (`""`) and multi-line fields are parsed and written correctly; malformed rows are reported and skipped.
- Automated test suite: **30 numbered scenarios + 1 optional live-database check (13A)**. Last run: **live MariaDB: 31 passed, 0 failed, 0 skipped; no database: 30 passed, 0 failed, 1 skipped** under OpenJDK `21.0.13.1` (`javac -Xlint:all` compiles with 0 errors and 0 warnings). See `documentation/Testing_Report.md`.

## 2. Requirements

| Requirement | Details |
|---|---|
| JDK | **JDK 21 LTS** (verified on OpenJDK `21.0.13.1`) |
| Tools | Windows Command Prompt / PowerShell, Linux/macOS terminal, or VS Code (Extension Pack for Java) |
| MySQL Server | MySQL 8.x / MariaDB 10.x+ running on `localhost:3306` |
| JDBC Driver JAR | **Included** at `lib/mysql-connector-j.jar` (MySQL Connector/J 8.4.0) |

## 3. Folder structure

```
IRCTC_Tatkal_Railway_Project/
├── src/
│   └── com/
│       └── irctc/
│           ├── app/          Main, Application, MenuManager, InputHandler
│           ├── model/        User, Admin, Ticket, GeneralTicket, TatkalTicket, Passenger,
│           │                 Booking, BookingRequest, Route, TrainSchedule, Seat,
│           │                 SeatInventory, Station
│           ├── service/      Reservable, ReservationService, BookingManager,
│           │                 CancellationManager, TrainSearchManager,
│           │                 WaitingListManager, WaitingList, Train
│           ├── database/     DatabaseConnection, UserDAO, TrainDAO, TicketDAO,
│           │                 PassengerDAO, BookingDAO
│           ├── concurrency/  BookingProcessor, BookingProducer, BookingConsumer,
│           │                 TatkalSimulationRunner
│           ├── exception/    ReservationException + 5 subclasses
│           ├── utility/      FareCalculator, PNRGenerator, TrainFareComparator,
│           │                 PassengerPriorityComparator, ThreadLifecycleMonitor,
│           │                 FilePersistenceManager, PasswordHasher
│           └── test/         SystemTestSuite
├── lib/
│   └── mysql-connector-j.jar   Official MySQL Connector/J 8.4.0 JDBC driver
├── sql/
│   └── schema.sql            MySQL/MariaDB schema, relationships, and sample trains
├── documentation/
│   ├── Project_Report.md
│   ├── Problem_Statement_and_Objectives.md
│   ├── Java_Concepts_Mapping.md
│   ├── Class_Diagram.md
│   ├── Application_Flowchart.md
│   └── Testing_Report.md
├── .env.example              Sample environment variable template (no real passwords)
├── .gitignore
└── README.md
```

## 4. Compile and run (Windows & Linux/macOS)

Open a terminal inside `IRCTC_Tatkal_Railway_Project/` (the folder containing `src/` and `lib/`).

**Windows Command Prompt (CMD):**
```bat
if not exist out mkdir out
javac -d out -sourcepath src src\com\irctc\app\Main.java src\com\irctc\test\SystemTestSuite.java
set IRCTC_DB_URL=jdbc:mysql://localhost:3306/irctc_db?useSSL=false&allowPublicKeyRetrieval=true
set IRCTC_DB_USER=root
set IRCTC_DB_PASSWORD=your_mysql_password
java -cp "out;lib\mysql-connector-j.jar" com.irctc.app.Main
```

**Windows PowerShell:**
```powershell
New-Item -ItemType Directory -Force -Path out | Out-Null
javac -d out -sourcepath src src\com\irctc\app\Main.java src\com\irctc\test\SystemTestSuite.java
$env:IRCTC_DB_URL="jdbc:mysql://localhost:3306/irctc_db?useSSL=false&allowPublicKeyRetrieval=true"
$env:IRCTC_DB_USER="root"
$env:IRCTC_DB_PASSWORD="your_mysql_password"
java -cp "out;lib\mysql-connector-j.jar" com.irctc.app.Main
```

**Linux / macOS:**
```bash
mkdir -p out
javac -d out -sourcepath src src/com/irctc/app/Main.java src/com/irctc/test/SystemTestSuite.java
export IRCTC_DB_URL="jdbc:mysql://localhost:3306/irctc_db?useSSL=false&allowPublicKeyRetrieval=true"
export IRCTC_DB_USER="root"
export IRCTC_DB_PASSWORD="your_mysql_password"
java -cp "out:lib/mysql-connector-j.jar" com.irctc.app.Main
```

**Run the automated test suite (`SystemTestSuite`):**
- **Windows:** `java -cp "out;lib\mysql-connector-j.jar" com.irctc.test.SystemTestSuite`
- **Linux / macOS:** `java -cp "out:lib/mysql-connector-j.jar" com.irctc.test.SystemTestSuite`
Expected last lines:
- **With a live database** (`IRCTC_DB_PASSWORD` set and server running): `Total Checks Executed : 31`, `Tests Passed : 31`, `Tests Failed : 0`, `Tests Skipped (not run) : 0`.
- **Without a database** (offline fallback): `Total Checks Executed : 30`, `Tests Passed : 30`, `Tests Failed : 0`, `Tests Skipped (not run) : 1` (Scenario 13A is reported as `[SKIP]`, never as passed).

**Open and run in VS Code:**
1. Install **Extension Pack for Java** in VS Code.
2. Open the `IRCTC_Tatkal_Railway_Project` folder (`File -> Open Folder...`).
3. Open `src/com/irctc/app/Main.java` and click **Run** (or press `F5` using `.vscode/launch.json` -> *Run IRCTC Simulator (Interactive Console)*).
4. To run tests in VS Code, open `src/com/irctc/test/SystemTestSuite.java` and click **Run** (or select *Run Comprehensive Test Suite*).

## 5. Using the application

The main menu appears again after every action until you choose **13 (Exit System)**. When you choose an option, the program may ask follow-up questions; answer those (do not type a menu number there).

| Option | Action |
|---|---|
| 1 / 2 | Register / log in |
| 3 | Search trains by route & optional max-fare filter (try `NDLS` to `BPL`) |
| 4 | Check seat availability & estimated single-seat fares (e.g. `12002`) |
| 5 | Book General or Tatkal ticket |
| 6 | View ticket using PNR |
| 7 | View booking history |
| 8 | Cancel ticket (shows refund and any promotion) |
| 9 | View waiting list of a train |
| 10 | Admin login and operations |
| 11 | Run Concurrent Tatkal Booking Rush Simulation (try train `12952`, `6` passengers) |
| 12 | File Import / Export & Ticket Backup (Receipts & CSV) |
| 13 | Exit System |

**Pre-loaded data (created by `Application.seedInitialData()` each time the program starts)**

| Item | Value |
|---|---|
| Admin account | username `admin`, password `admin123` (default demo credential; stored only as a salted PBKDF2 hash) |
| Passenger account | username `rahul`, password `pass123` (default demo credential; stored only as a salted PBKDF2 hash) |
| Train 12952 | Mumbai Rajdhani, NDLS to MMCT, base fare Rs. 2150 |
| Train 22436 | Vande Bharat, NDLS to BSB, base fare Rs. 1750 |
| Train 12002 | Bhopal Shatabdi, NDLS to BPL, base fare Rs. 1280 |

When connected to MySQL/MariaDB, registered users, added trains, tickets, passengers, and bookings persist in `irctc_db` across restarts; in offline fallback mode, session changes are stored in Java collections in memory (with local CSV backup available via Option 12).

## 6. Database (JDBC & MySQL) setup

> **Verified status (last run, this ZIP):** OpenJDK `21.0.13.1`, `lib/mysql-connector-j.jar` (8.4.0) and a live local **MariaDB 10.11.14** on `localhost:3306`. `sql/schema.sql` loaded cleanly (5 tables, 3 trains); `SystemTestSuite` passed 31/31 including the live connection check (Scenario 13A); and through the real console menus: registration, login (wrong password rejected, correct password accepted), a General-quota booking, viewing the ticket by PNR after restarting the JVM, and cancellation (`tickets` and `passengers` rows became `CANCELLED`, `bookings.payment_status` became `REFUNDED`) all worked against the live tables. **Not re-tested on Oracle MySQL Server** (only MariaDB was available); the SQL is standard and Connector/J is the MySQL driver, but treat Oracle MySQL as untested.

**Step 1 – Create the database and tables.** Make sure MySQL Server is running, then run:
```bash
mysql -u root -p < sql/schema.sql
```
This creates database `irctc_db`, tables `users`, `trains`, `tickets`, `passengers`, `bookings`, and the three sample trains (`12952`, `22436`, `12002`). **No users are inserted by SQL:** passwords must be stored as PBKDF2 hashes that only the Java program can create, so `Application.seedInitialData()` creates `admin` and `rahul` (hashed) the first time the program connects.

**Upgrading an existing database** created before password hashing was added: run `ALTER TABLE users MODIFY password VARCHAR(255) NOT NULL;`. Old plain-text rows are converted to hashes automatically the first time each user is loaded (verified on live MariaDB).

**Step 2 – Configure database credentials via environment variables (see `.env.example`).**
No database password is hardcoded in `DatabaseConnection.java`. Set `IRCTC_DB_PASSWORD` in your shell (`IRCTC_DB_URL` and `IRCTC_DB_USER` are optional overrides for defaults `jdbc:mysql://localhost:3306/irctc_db?useSSL=false&allowPublicKeyRetrieval=true` and `root`):

- **Windows (Command Prompt):**
  ```bat
  set IRCTC_DB_URL=jdbc:mysql://localhost:3306/irctc_db?useSSL=false&allowPublicKeyRetrieval=true
  set IRCTC_DB_USER=root
  set IRCTC_DB_PASSWORD=your_mysql_password
  ```
- **Windows (PowerShell):**
  ```powershell
  $env:IRCTC_DB_URL="jdbc:mysql://localhost:3306/irctc_db?useSSL=false&allowPublicKeyRetrieval=true"
  $env:IRCTC_DB_USER="root"
  $env:IRCTC_DB_PASSWORD="your_mysql_password"
  ```
- **Linux / macOS (bash/zsh):**
  ```bash
  export IRCTC_DB_URL="jdbc:mysql://localhost:3306/irctc_db?useSSL=false&allowPublicKeyRetrieval=true"
  export IRCTC_DB_USER="root"
  export IRCTC_DB_PASSWORD="your_mysql_password"
  ```
*(You can alternatively pass `-Dirctc.db.url=...`, `-Dirctc.db.user=...`, and `-Dirctc.db.password=...` as JVM flags. If MySQL is offline or `IRCTC_DB_PASSWORD` is unset, `DatabaseConnection` prints the exact reason at startup and in DAO warnings rather than masking failures.)*

**Step 3 – Run with the bundled `lib/mysql-connector-j.jar`.**
`lib/mysql-connector-j.jar` (official MySQL Connector/J 8.4.0) is already included in `lib/`, and `.vscode/settings.json` / `.vscode/tasks.json` load `lib/**/*.jar` automatically.
```bat
:: Windows CMD
java -cp "out;lib\mysql-connector-j.jar" com.irctc.app.Main
java -cp "out;lib\mysql-connector-j.jar" com.irctc.test.SystemTestSuite
```

**Step 4 – Verify the database operations.**
1. Launch `com.irctc.app.Main` and check the startup status line (`>> [DATABASE STATUS] CONNECTED to live database...`).
2. Register a user (option 1) and book a ticket (option 5), then check in MySQL:
   ```sql
   USE irctc_db;
   SELECT * FROM users;
   SELECT * FROM trains;
   SELECT * FROM tickets;
   SELECT * FROM passengers;
   SELECT * FROM bookings;
   ```
3. Cancel the ticket (option 8) and check `SELECT pnr, booking_status FROM tickets;` (`CANCELLED`) and `SELECT pnr, payment_status FROM bookings;` (`REFUNDED`).

Notes on startup seeding and DB sync:
- On launch, `DatabaseConnection.printStartupStatus()` prints whether the simulator is `CONNECTED` to a live database or running in `OFFLINE / IN-MEMORY DEMO MODE` (with the exact driver/connection reason).
- `Application.seedInitialData()` checks `findUserByUsername(...)` and `findTrainByNumber(...)` before inserting defaults, loads any existing trains via `trainDAO.loadAllTrains()`, and hydrates persisted tickets, passengers, bookings, occupied seats, and waiting lists via `TicketDAO`, `PassengerDAO`, and `BookingDAO`.
- `BookingDAO` (`saveBooking`, `updatePaymentStatusByPnr`, `findBookingsByUserId`, `findAllBookings`), `TicketDAO` (`saveTicket`, `findTicketByPnr`, `loadAllTickets`, `updateTicketStatus`), `PassengerDAO` (`savePassenger`, `findPassengersByPnr`, `cancelPassengersByPnr`, `updatePassengerStatusAndSeat`), and `TrainDAO` (`updateTrainFare`, `deleteTrain`, `loadAllTrains`) are wired into the menu workflow.

## 7. Known limitations (short list)

- The `trains` table does not store operating days, coach layout or route stops, so trains reloaded from the database get default values for those fields. CSV import keeps them in memory for the session.
- There is no password-strength policy, login lockout or password reset.
- MySQL/MariaDB integration was tested on MariaDB 10.11.14 only; Oracle MySQL Server was not tested.

- Payment, Tatkal time window, ID-proof validation and refunds are simulated (see `documentation/Problem_Statement_and_Objectives.md`).
- User-defined interfaces `Reservable` and `@FunctionalInterface TicketRule` are implemented; CSV import/export (`exports/*.csv`) provides local file persistence alongside JDBC.
- Waiting list cancellation and promotion logic verified (cancelled passengers are never promoted; Scenarios 18–19).

## 8. Documentation index

| File | Content |
|---|---|
| `documentation/Project_Report.md` | Full report covering problem, objectives, design, course concepts, and rubric alignment |
| `documentation/Problem_Statement_and_Objectives.md` | Problem, objectives, scope, use cases, limitations |
| `documentation/Java_Concepts_Mapping.md` | Lecture-wise mapping (Lectures 1–60) to real classes and methods |
| `documentation/Class_Diagram.md` | Mermaid class diagrams |
| `documentation/Application_Flowchart.md` | Mermaid flowcharts |
| `documentation/Testing_Report.md` | Actual OpenJDK 21 compilation & test results (live DB 31/31; offline 30 passed + 1 skipped), live DB checks, and milestones |
