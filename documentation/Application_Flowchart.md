# Application Flowchart – IRCTC Tatkal Railway Reservation Simulator

These flowcharts are based on the real control flow in `Application.start()`, the `handle...()` methods, `ReservationService.bookTicket()`, `CancellationManager.cancelTicket()` and `TatkalSimulationRunner.runSimulation()`. Written in [Mermaid](https://mermaid.js.org/); paste a block into <https://mermaid.live> or open this file in a Markdown viewer with Mermaid support.

---

## 1. Overall application flow (main menu loop)

`Main.main()` creates an `Application`, whose constructor builds all managers and DAOs and calls `seedInitialData()`. `start()` then loops until the user chooses option 13.

```mermaid
flowchart TD
    A([Start: Main.main]) --> B["new Application()<br/>create managers and DAOs"]
    B --> C["seedInitialData()<br/>admin, user rahul, 3 trains + DB load"]
    C --> D[Print welcome banner & DB startup status]
    D --> E[Print main menu]
    E --> F["Read choice 1 to 13<br/>InputHandler.readInt"]
    F -->|invalid or out of range| F2[Show validation error and ask again]
    F2 --> F
    F --> G{Choice}
    G -->|1| H1[Register passenger]
    G -->|2| H2[Login passenger]
    G -->|3| H3[Search trains by route & fare]
    G -->|4| H4[Check seat availability & fare]
    G -->|5| H5[Book Tatkal or General ticket]
    G -->|6| H6[View ticket by PNR]
    G -->|7| H7[View booking history]
    G -->|8| H8[Cancel ticket]
    G -->|9| H9[View waiting list]
    G -->|10| H10[Admin login and operations]
    G -->|11| H11[Tatkal rush simulation]
    G -->|12| H12[File Import/Export & Ticket Backup]
    G -->|13| Z[Close DB connection and print goodbye]
    H1 --> E
    H2 --> E
    H3 --> E
    H4 --> E
    H5 --> E
    H6 --> E
    H7 --> E
    H8 --> E
    H9 --> E
    H10 --> E
    H11 --> E
    H12 --> E
    Z --> Y([End])
```

---

## 2. Registration and login

```mermaid
flowchart TD
    R1([Option 1: Register]) --> R2[Read username]
    R2 --> R3{"userDAO.findUserByUsername<br/>already exists?"}
    R3 -->|yes| R4[Show: username already registered]
    R3 -->|no| R5["Read password, full name,<br/>email and phone"]
    R5 --> R6["new User(...)<br/>userDAO.saveUser"]
    R6 --> R7[Set currentUser and show success]

    L1([Option 2: Login]) --> L2[Read username and password]
    L2 --> L3{"User found and<br/>verifyPassword true?"}
    L3 -->|yes| L4[Set currentUser and welcome]
    L3 -->|no| L5[Show: Authentication Failed]
```

---

## 3. Ticket booking flow (option 5)

```mermaid
flowchart TD
    B1([Option 5: Book ticket]) --> B2[Display all trains]
    B2 --> B3[Read train number]
    B3 --> B4{"findTrainByNumber<br/>found?"}
    B4 -->|no: TrainNotFoundException| B5[Show error and return to menu]
    B4 -->|yes| B6["Ask: Tatkal quota? Y/N<br/>Read journey date"]
    B6 --> B7[Read number of passengers 1 to 4]
    B7 --> B8{Tatkal?}
    B8 -->|yes| B9[Read ID proof type and number]
    B8 -->|no| B10
    B9 --> B10["For each passenger read:<br/>name, age, gender, berth preference"]
    B10 --> B11["Build BookingRequest<br/>ReservationService.bookTicket"]
    B11 --> B12{"validatePassenger<br/>for every passenger OK?"}
    B12 -->|no: InvalidPassengerException| B13[Show Booking Failed message]
    B12 -->|yes| B14["For each passenger:<br/>SeatInventory.allocateSeat<br/>synchronized on inventoryLock"]
    B14 --> B15{Seat found?}
    B15 -->|yes| B16["Status CONFIRMED<br/>or TATKAL_CONFIRMED"]
    B15 -->|no| B17["WaitingListManager.addToWaitingList<br/>status WL-n"]
    B16 --> B18[Next passenger]
    B17 --> B18
    B18 --> B14
    B18 -->|all passengers done| B19["Overall status:<br/>CONFIRMED, PARTIALLY_CONFIRMED<br/>or WAITING_LIST"]
    B19 --> B20["FareCalculator.calculateTotalFare<br/>PNRGenerator.generatePNR"]
    B20 --> B21["Create TatkalTicket or GeneralTicket<br/>and Booking record"]
    B21 --> B22["BookingManager.recordBooking<br/>in-memory"]
    B22 --> B23[Print ERS ticket]
    B23 --> B24["ticketDAO.saveTicket<br/>passengerDAO.savePassenger"]
    B24 --> B25([Back to main menu])
    B13 --> B25
    B5 --> B25
```

---

## 4. Cancellation and waiting-list promotion (option 8)

```mermaid
flowchart TD
    C1([Option 8: Cancel ticket]) --> C2[Read PNR]
    C2 --> C3{User confirms Y?}
    C3 -->|no| C4[Cancellation aborted]
    C3 -->|yes| C5[CancellationManager.cancelTicket]
    C5 --> C6{"PNR blank, not found<br/>or already CANCELLED?"}
    C6 -->|yes: InvalidCancellationException| C7[Show Cancellation Error]
    C6 -->|no| C8[Find train of the ticket]
    C8 --> C9["For each passenger:<br/>release seat if one is allocated;<br/>if waitlisted, remove from queue;<br/>set status CANCELLED"]
    C9 --> C10[Set ticket status CANCELLED<br/>set booking payment REFUNDED]
    C10 --> C11{Ticket type}
    C11 -->|TATKAL| C12[Refund = 50 percent of total fare]
    C11 -->|GENERAL| C13[Refund = 80 percent of total fare]
    C12 --> C14
    C13 --> C14["promoteWaitingListPassengers<br/>for each released seat"]
    C14 --> C15{"Eligible non-cancelled<br/>waitlisted passenger found<br/>and seat allocated?"}
    C15 -->|yes| C16["Status CONFIRMED PROMOTED<br/>update ticket status<br/>print PROMOTION ALERT"]
    C15 -->|no| C17[Stop promotion]
    C16 --> C14
    C17 --> C18["ticketDAO.updateTicketStatus CANCELLED<br/>print refund amount"]
    C18 --> C19([Back to main menu])
    C4 --> C19
    C7 --> C19
```

---

## 5. Concurrent Tatkal rush simulation (option 11)

Producer-consumer coordination with `BookingProcessor` (a bounded buffer using `wait()` / `notifyAll()`).

```mermaid
flowchart TD
    S1([Option 11: Tatkal simulation]) --> S2[Read train number and number of passengers 2 to 10]
    S2 --> S3{Train found?}
    S3 -->|no| S4[Print simulation error message]
    S3 -->|yes| S5["Create BookingProcessor capacity 4<br/>build N BookingRequests"]
    S5 --> S6["Split requests between Producer-A<br/>priority 10 and Producer-B priority 5"]
    S6 --> S7["Start daemon monitor thread<br/>prints queue size and Tatkal seats"]
    S7 --> S8["Start Consumer-Engine-1 and 2<br/>they wait while queue is empty"]
    S8 --> S9[Start both producer threads]
    S9 --> P1

    subgraph PRODUCER ["Producer thread run()"]
        P1[produce request] --> P2{"Queue full?<br/>guarded while loop"}
        P2 -->|yes| P3["wait()"]
        P3 --> P2
        P2 -->|no| P4["addLast request<br/>notifyAll()"]
    end

    subgraph CONSUMER ["Consumer thread run()"]
        K1[consume request] --> K2{"Queue empty and<br/>not shut down?"}
        K2 -->|yes| K3["wait()"]
        K3 --> K2
        K2 -->|no| K4["removeFirst<br/>notifyAll()"]
        K4 --> K5["ReservationService.bookTicket<br/>synchronized"]
        K5 --> K6[Print BOOKING SUCCESS or REJECTED]
    end

    P4 --> M1["Main thread: producer.join<br/>for both producers"]
    K6 --> M1
    M1 --> M2[Wait until queue is empty]
    M2 --> M3["processor.shutdown<br/>notifyAll wakes consumers"]
    M3 --> M4["consumer.join 1000 ms<br/>interrupt if still alive"]
    M4 --> M5["Print final summary:<br/>remaining Tatkal seats and waitlist count"]
    M5 --> M6([Back to main menu])
    S4 --> M6
```

---

## 6. Admin operations (option 10)

```mermaid
flowchart TD
    A1([Option 10: Admin]) --> A2[Read admin username and password]
    A2 --> A3{"User exists, isAdmin<br/>and password correct?"}
    A3 -->|no| A4[Access Denied and return to main menu]
    A3 -->|yes| A5[Show admin menu]
    A5 --> A6{Choice 1 to 7}
    A6 -->|1| A7["Add new train<br/>trainSearchManager.addTrain<br/>trainDAO.saveTrain"]
    A6 -->|2| A8[View all trains sorted by number]
    A6 -->|3| A9[Update base fare of a train]
    A6 -->|4| A10[View all booking records]
    A6 -->|5| A11[View train waiting list]
    A6 -->|6| A12[View seat matrix of a train]
    A6 -->|7| A13[Exit admin menu]
    A7 --> A5
    A8 --> A5
    A9 --> A5
    A10 --> A5
    A11 --> A5
    A12 --> A5
    A13 --> A14([Back to main menu])
```

---

## 7. JDBC data access flow (every DAO method)

```mermaid
flowchart TD
    D1([DAO method called]) --> D2["Always update in-memory HashMap<br/>for save operations"]
    D2 --> D3["DatabaseConnection.getConnection"]
    D3 --> D4{"MySQL driver class found<br/>by Class.forName?"}
    D4 -->|no| D5[Return null: in-memory mode]
    D4 -->|yes| D6["DriverManager.getConnection<br/>URL, user, password"]
    D6 --> D7{Connection succeeded?}
    D7 -->|no: SQLException| D5
    D7 -->|yes| D8["conn.prepareStatement SQL<br/>set parameters"]
    D8 --> D9["executeUpdate or executeQuery<br/>read ResultSet"]
    D9 --> D10[Close ResultSet and PreparedStatement]
    D5 --> D11([Return result from in-memory store])
    D10 --> D12([Return result from database])
```

When `IRCTC_DB_PASSWORD` and `lib/mysql-connector-j.jar` are configured against a running MySQL/MariaDB server (`D8`–`D10`), records persist across JVM restarts; if the database is unreachable, the DAOs report the SQL error or fall back cleanly to in-memory collections (`D5`).
