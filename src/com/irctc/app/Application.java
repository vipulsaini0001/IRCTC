package com.irctc.app;

import com.irctc.concurrency.TatkalSimulationRunner;
import com.irctc.database.BookingDAO;
import com.irctc.database.DatabaseConnection;
import com.irctc.database.PassengerDAO;
import com.irctc.database.TicketDAO;
import com.irctc.database.TrainDAO;
import com.irctc.database.UserDAO;
import com.irctc.exception.InvalidBookingException;
import com.irctc.exception.InvalidCancellationException;
import com.irctc.exception.InvalidPassengerException;
import com.irctc.exception.ReservationException;
import com.irctc.exception.SeatUnavailableException;
import com.irctc.exception.TrainNotFoundException;
import com.irctc.model.Admin;
import com.irctc.model.Booking;
import com.irctc.model.BookingRequest;
import com.irctc.model.Passenger;
import com.irctc.model.Route;
import com.irctc.model.Station;
import com.irctc.model.Ticket;
import com.irctc.model.TrainSchedule;
import com.irctc.model.User;
import com.irctc.service.BookingManager;
import com.irctc.service.ReservationService;
import com.irctc.service.Train;
import com.irctc.service.TrainSearchManager;
import com.irctc.service.WaitingListManager;
import com.irctc.utility.FareCalculator;
import com.irctc.utility.FilePersistenceManager;
import com.irctc.utility.PNRGenerator;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/**
 * Main Application Controller managing state, sessions, and workflow execution.
 * Demonstrates:
 * 1. Menu-Driven Console Architecture (Lectures 13-15)
 * 2. Multi-catch exception handling (Lectures 10-12)
 * 3. Typed Collections, Iterators, Lambdas, Streams & File I/O (Lectures 16-54)
 * 4. Integration with Services, DAOs, and Concurrency Runners.
 */
public class Application {

    private static final String ERROR_PREFIX = ">> [Error] ";
    private static final String TRAIN_NUMBER_PROMPT = "Enter Train Number: ";
    private static final String STATUS_CANCELLED = "CANCELLED";

    private final InputHandler inputHandler;
    private final TrainSearchManager trainSearchManager;
    private final BookingManager bookingManager;
    private final WaitingListManager waitingListManager;
    private final ReservationService reservationService;
    private final TatkalSimulationRunner simulationRunner;

    // Database DAOs
    private final UserDAO userDAO;
    private final TrainDAO trainDAO;
    private final PassengerDAO passengerDAO;
    private final TicketDAO ticketDAO;
    private final BookingDAO bookingDAO;

    // Session State
    private User currentUser;

    public Application() {
        this.inputHandler = new InputHandler();
        this.trainSearchManager = new TrainSearchManager();
        this.bookingManager = new BookingManager();
        this.waitingListManager = new WaitingListManager();
        this.reservationService = new ReservationService(trainSearchManager, bookingManager, waitingListManager);
        this.simulationRunner = new TatkalSimulationRunner(reservationService);

        this.userDAO = new UserDAO();
        this.trainDAO = new TrainDAO();
        this.passengerDAO = new PassengerDAO();
        this.ticketDAO = new TicketDAO(this.passengerDAO);
        this.bookingDAO = new BookingDAO();

        this.currentUser = null;

        seedInitialData();
    }

    /**
     * Seeds initial railway trains, routes, and default admin/passenger accounts,
     * and hydrates any persisted DB bookings/passengers when connected to MySQL.
     */
    private void seedInitialData() {
        // Preload Default Admin (skip insert if already present in DB)
        if (userDAO.findUserByUsername("admin") == null) {
            Admin admin = new Admin("admin", "admin123", "Chief Railway Controller", "admin@irctc.res.in", "9998887770", "EMP-001", "Northern Zone");
            userDAO.saveUser(admin);
        }

        // Preload Default Passenger
        if (userDAO.findUserByUsername("rahul") == null) {
            User sampleUser = new User("rahul", "pass123", "Rahul Sharma", "rahul@gmail.com", "9876543210");
            userDAO.saveUser(sampleUser);
        }

        // Load any persisted trains from DB if available
        List<Train> dbTrains = trainDAO.loadAllTrains();
        for (Train dbTrain : dbTrains) {
            trainSearchManager.addTrain(dbTrain);
        }

        // Ensure default trains have full intermediate stops, distances, and coach layouts
        seedOrEnrichDefaultTrain(new Train("12952", "MUMBAI RAJDHANI EXP",
                new Route("NDLS", "MMCT", 1386.0, new String[]{"KOTA", "RATLAM", "VADODARA", "SURAT"}),
                new TrainSchedule("16:55", "08:35", 15.6, "DAILY"), 4, 6, 25, 2150.0));

        seedOrEnrichDefaultTrain(new Train("22436", "VANDE BHARAT EXPRESS",
                new Route("NDLS", "BSB", 759.0, new String[]{"CNB", "PRYJ"}),
                new TrainSchedule("06:00", "14:00", 8.0, "TUE, WED, FRI, SAT, SUN"), 4, 6, 30, 1750.0));

        seedOrEnrichDefaultTrain(new Train("12002", "BHOPAL SHATABDI EXP",
                new Route("NDLS", "BPL", 707.0, new String[]{"MATHURA", "AGRA", "GWALIOR", "JHANSI"}),
                new TrainSchedule("06:15", "14:40", 8.4, "DAILY"), 3, 6, 20, 1280.0));

        // Hydrate persisted tickets and bookings across restarts when live DB is connected
        syncPersistedBookingsFromDatabase();
    }

    private Train findExistingTrain(String trainNumber) {
        try {
            return trainSearchManager.findTrainByNumber(trainNumber);
        } catch (TrainNotFoundException e) {
            return null;
        }
    }

    /**
     * Registers the given default train, preserving the name and base fare of an already
     * persisted train with the same number while refreshing its route, schedule and coach layout.
     */
    private void seedOrEnrichDefaultTrain(Train defaults) {
        Train existing = findExistingTrain(defaults.getTrainNumber());
        if (existing != null) {
            defaults.setTrainName(existing.getTrainName());
            defaults.setBaseFare(existing.getBaseFare());
        }
        trainSearchManager.addTrain(defaults);

        if (existing == null && trainDAO.findTrainByNumber(defaults.getTrainNumber()) == null) {
            trainDAO.saveTrain(defaults);
        }
    }

    private void syncPersistedBookingsFromDatabase() {
        if (!DatabaseConnection.isConnected()) {
            return;
        }
        List<Ticket> dbTickets = ticketDAO.loadAllTickets();
        List<Booking> dbBookings = bookingDAO.findAllBookings();

        HashMap<String, Booking> bookingByPnr = new HashMap<>();
        for (Booking b : dbBookings) {
            bookingByPnr.put(b.getPnr(), b);
        }

        for (Ticket ticket : dbTickets) {
            PNRGenerator.registerExistingPNR(ticket.getPnr());
            Booking matchingBooking = bookingByPnr.get(ticket.getPnr());
            bookingManager.recordBooking(ticket, matchingBooking);

            if (!STATUS_CANCELLED.equalsIgnoreCase(ticket.getBookingStatus())) {
                restoreTicketSeatsAndWaitingList(ticket);
            }
        }
    }

    private void restoreTicketSeatsAndWaitingList(Ticket ticket) {
        Train train = findExistingTrain(ticket.getTrainNumber());
        if (train == null) {
            // Train may have been removed from active schedules; ticket remains viewable
            return;
        }
        for (Passenger p : ticket.getPassengerList()) {
            restorePassengerAllocation(train, p);
        }
    }

    private void restorePassengerAllocation(Train train, Passenger p) {
        String seatNum = p.getAllocatedSeatNumber();
        String status = p.getBookingStatus();
        if (seatNum != null && !"NONE".equals(seatNum) && !STATUS_CANCELLED.equalsIgnoreCase(status)) {
            train.getSeatInventory().markSeatOccupied(seatNum, p.getPassengerId());
        } else if (status != null && status.startsWith("WAITING_LIST")) {
            waitingListManager.addToWaitingList(train.getTrainNumber(), p);
        }
    }

    /**
     * Starts the main console event loop.
     */
    public void start() {
        MenuManager.printWelcomeBanner();
        DatabaseConnection.printStartupStatus();
        boolean running = true;

        while (running) {
            String activeUserName = (currentUser != null) ? currentUser.getFullName() : null;
            MenuManager.printMainMenu(activeUserName);

            int choice = inputHandler.readInt("Select an option (1-13): ", 1, 13);
            switch (choice) {
                case 1 -> handleRegister();
                case 2 -> handleLogin();
                case 3 -> handleSearchTrains();
                case 4 -> handleCheckSeatAvailability();
                case 5 -> handleBookTicket();
                case 6 -> handleViewTicketUsingPnr();
                case 7 -> handleViewBookingHistory();
                case 8 -> handleCancelTicket();
                case 9 -> handleViewWaitingList();
                case 10 -> handleAdminSection();
                case 11 -> handleRunTatkalSimulation();
                case 12 -> handleFileOperations();
                case 13 -> {
                    System.out.println("\nThank you for using IRCTC Tatkal Railway Reservation Simulator. Happy Journey!\n");
                    DatabaseConnection.closeConnection();
                    inputHandler.close();
                    running = false;
                }
                default -> System.out.println("Invalid selection. Please try again.");
            }
        }
    }

    // -------------------------------------------------------------
    // Menu Handlers
    // -------------------------------------------------------------

    private void handleRegister() {
        System.out.println("\n--- [ PASSENGER REGISTRATION ] ---");
        String username = inputHandler.readNonEmptyString("Enter unique username: ");
        if (userDAO.findUserByUsername(username) != null || userDAO.isUsernameTaken(username)) {
            System.out.println(ERROR_PREFIX + "Username already registered! Please choose a different username.");
            return;
        }

        String password = inputHandler.readNonEmptyString("Enter password: ");
        String fullName = inputHandler.readNonEmptyString("Enter full name: ");
        String email = inputHandler.readNonEmptyString("Enter email address: ");
        String phone = inputHandler.readNonEmptyString("Enter 10-digit mobile number: ");

        User newUser = new User(username, password, fullName, email, phone);
        boolean saved = userDAO.saveUser(newUser);
        if (saved) {
            this.currentUser = newUser;
            System.out.println(">> [Success] Registration successful! Logged in as: " + fullName);
        } else {
            System.out.println(">> [Error] Registration failed in database (check duplicate email/username or DB constraints).");
        }
    }

    private void handleLogin() {
        System.out.println("\n--- [ PASSENGER LOGIN ] ---");
        String username = inputHandler.readNonEmptyString("Enter username: ");
        String password = inputHandler.readNonEmptyString("Enter password: ");

        User user = userDAO.findUserByUsername(username);
        if (user != null && user.verifyPassword(password)) {
            this.currentUser = user;
            System.out.println(">> [Success] Welcome back, " + user.getFullName() + "!");
        } else {
            System.out.println(">> [Authentication Failed] Invalid username or password.");
        }
    }

    private void handleSearchTrains() {
        System.out.println("\n--- [ SEARCH TRAINS BY ROUTE & FARE ] ---");
        List<String> stations = trainSearchManager.getDistinctStationsServed();
        System.out.println("Stations Served: " + stations);
        String source = inputHandler.readNonEmptyString("Enter Source Station Code: ").toUpperCase();
        String destination = inputHandler.readNonEmptyString("Enter Destination Station Code: ").toUpperCase();

        List<Train> matches = trainSearchManager.searchByRoute(source, destination);
        if (matches.isEmpty()) {
            System.out.println(">> No direct trains found between " + source + " and " + destination + ".");
            System.out.println("Tip: Use option 4 to see all available trains and their routes.");
        } else {
            System.out.println("\nFound " + matches.size() + " train(s) running between " + source + " and " + destination + ":");
            matches.forEach(System.out::println);
            if (inputHandler.readYesNo("Filter all trains by maximum base fare?")) {
                double maxFare = inputHandler.readDouble("Enter maximum base fare (Rs): ", 100.0);
                List<Train> affordable = trainSearchManager.filterTrains(t -> t.getBaseFare() <= maxFare);
                if (affordable.isEmpty()) {
                    System.out.println(">> No trains found under Rs. " + maxFare);
                } else {
                    System.out.println("\nTrains with Base Fare <= Rs. " + maxFare + ":");
                    affordable.forEach(System.out::println);
                }
            }
        }
    }

    private void handleCheckSeatAvailability() {
        System.out.println("\n--- [ CHECK TRAIN SEAT AVAILABILITY ] ---");
        trainSearchManager.displayAllTrains();

        String trainNumber = inputHandler.readNonEmptyString(TRAIN_NUMBER_PROMPT);
        try {
            Train train = trainSearchManager.findTrainByNumber(trainNumber);
            System.out.println("\n=======================================================");
            System.out.println("TRAIN: " + train.getTrainNumber() + " - " + train.getTrainName());
            System.out.println("General Quota Available Seats : " + train.getAvailableGeneralSeats()
                    + String.format(" (Est. Single Fare: Rs. %.2f)", FareCalculator.calculateFare(train.getBaseFare(), 1, false)));
            System.out.println("Tatkal Quota Available Seats  : " + train.getAvailableTatkalSeats()
                    + String.format(" (Est. Single Fare: Rs. %.2f)", FareCalculator.calculateFare(train.getBaseFare(), 1, true)));
            System.out.println("Waiting List Queue Count      : " + waitingListManager.getWaitingCount(trainNumber));
            System.out.println("=======================================================");
        } catch (TrainNotFoundException tnfe) {
            System.out.println(ERROR_PREFIX + tnfe.getMessage());
        }
    }

    private void handleBookTicket() {
        System.out.println("\n--- [ BOOK RAILWAY TICKET ] ---");
        if (currentUser == null) {
            System.out.println(">> You are currently booking as Guest. (Login recommended to link bookings to your profile)");
        }

        trainSearchManager.displayAllTrains();
        String trainNumber = inputHandler.readNonEmptyString("Enter Train Number to Book: ");

        try {
            trainSearchManager.findTrainByNumber(trainNumber);
        } catch (TrainNotFoundException tnfe) {
            System.out.println(ERROR_PREFIX + tnfe.getMessage());
            return;
        }

        boolean isTatkal = inputHandler.readYesNo("Book under TATKAL Quota?");
        String journeyDate = inputHandler.readNonEmptyString("Enter Journey Date (YYYY-MM-DD): ");

        int passengerCount = inputHandler.readInt("Enter number of passengers (1 to 4): ", 1, 4);
        ArrayList<Passenger> passengers = new ArrayList<>();

        String idProofType = "AADHAAR";
        String idProofNumber = "NONE";

        if (isTatkal) {
            System.out.println("\n[Tatkal Requirement: Primary passenger ID proof is mandatory]");
            idProofType = inputHandler.readNonEmptyString("Enter ID Proof Type (AADHAAR / PAN / PASSPORT / VOTER_ID): ").toUpperCase();
            idProofNumber = inputHandler.readNonEmptyString("Enter ID Proof Number: ");
        }

        for (int i = 1; i <= passengerCount; i++) {
            System.out.println("\nEnter Details for Passenger #" + i + ":");
            String name = inputHandler.readNonEmptyString("Passenger Full Name: ");
            int age = inputHandler.readInt("Passenger Age (1 - 120): ", 1, 120);
            String gender = inputHandler.readNonEmptyString("Gender (M/F/O): ").toUpperCase();
            System.out.println("Berth Preferences: LOWER, MIDDLE, UPPER, SIDE_LOWER, SIDE_UPPER");
            String berthPref = inputHandler.readNonEmptyString("Berth Preference: ").toUpperCase();

            String passId = "P-" + System.currentTimeMillis() + "-" + i;
            Passenger passenger = new Passenger(passId, name, age, gender, berthPref);
            passengers.add(passenger);
        }

        String reqId = "REQ-" + (System.currentTimeMillis() % 1000000L);
        BookingRequest request = new BookingRequest(reqId, trainNumber, currentUser, passengers,
                isTatkal, journeyDate, idProofType, idProofNumber);

        // Demonstrates Multi-Catch exception handling (Lectures 10-12)
        try {
            System.out.println("\nProcessing booking request with seat allocation engine...");
            Ticket bookedTicket = reservationService.bookTicket(request);

            System.out.println("\n>> [BOOKING PROCESSED SUCCESSFULLY!]");
            bookedTicket.printTicketDetails();

            // Save to Database DAOs (tickets, passengers, bookings)
            boolean ticketSaved = ticketDAO.saveTicket(bookedTicket);
            boolean allPassengersSaved = true;
            for (int k = 0; k < passengers.size(); k++) {
                if (!passengerDAO.savePassenger(passengers.get(k), bookedTicket.getPnr())) {
                    allPassengersSaved = false;
                }
            }
            Booking recorded = bookingManager.getBookingById("BK-" + bookedTicket.getPnr());
            boolean bookingSaved = (recorded == null) || bookingDAO.saveBooking(recorded);
            if (!ticketSaved || !allPassengersSaved || !bookingSaved) {
                System.out.println(">> [JDBC Warning] Ticket booked in session, but one or more database records failed to persist.");
            }

        } catch (InvalidPassengerException | InvalidBookingException | SeatUnavailableException e) {
            System.out.println(">> [Booking Failed] Validation or Inventory Error: " + e.getMessage());
        } catch (ReservationException re) {
            System.out.println(">> [Booking Failed] Reservation error occurred: " + re.getMessage());
        }
    }

    private void handleViewTicketUsingPnr() {
        System.out.println("\n--- [ VIEW TICKET STATUS USING PNR ] ---");
        String pnr = inputHandler.readNonEmptyString("Enter 10-digit PNR Number: ");

        Ticket ticket = null;
        if (DatabaseConnection.tryConnect()) {
            ticket = ticketDAO.findTicketByPnr(pnr);
            if (ticket != null) {
                Booking dbBooking = bookingDAO.findBookingById("BK-" + pnr);
                bookingManager.recordBooking(ticket, dbBooking);
            }
        }
        if (ticket == null) {
            ticket = reservationService.getTicketByPnr(pnr);
        }
        if (ticket == null) {
            ticket = ticketDAO.findTicketByPnr(pnr);
        }

        if (ticket != null) {
            ticket.printTicketDetails();
        } else {
            System.out.println(">> [Not Found] No ticket record found for PNR: " + pnr);
        }
    }

    private void handleViewBookingHistory() {
        System.out.println("\n--- [ BOOKING HISTORY ] ---");
        String searchUser;
        if (currentUser != null) {
            searchUser = currentUser.getUsername();
            System.out.println("Displaying bookings for logged in user: " + searchUser);
        } else {
            searchUser = inputHandler.readNonEmptyString("Enter your username to view bookings: ");
        }

        List<Booking> bookings;
        if (DatabaseConnection.tryConnect()) {
            bookings = bookingDAO.findBookingsByUserId(searchUser);
            String dbError = bookingDAO.getLastError();
            if (dbError != null) {
                System.out.println(">> [JDBC Error] Failed to fetch booking history from MySQL: " + dbError);
                return;
            }
        } else {
            bookings = reservationService.getUserBookings(searchUser);
            if (bookings == null || bookings.isEmpty()) {
                bookings = bookingDAO.findBookingsByUserId(searchUser);
            }
        }
        if (bookings == null || bookings.isEmpty()) {
            System.out.println(">> No booking transactions found for user: " + searchUser);
        } else {
            System.out.println("Found " + bookings.size() + " booking transaction(s):");
            bookings.forEach(System.out::println);
        }
    }

    private void handleCancelTicket() {
        System.out.println("\n--- [ CANCEL TICKET ] ---");
        String pnr = inputHandler.readNonEmptyString("Enter 10-digit PNR to Cancel: ");

        boolean confirm = inputHandler.readYesNo("Are you sure you want to cancel PNR " + pnr + "?");
        if (!confirm) {
            System.out.println("Cancellation aborted.");
            return;
        }

        try {
            // Ensure ticket and booking loaded from DB are present in bookingManager if restarted
            if (bookingManager.getTicketByPnr(pnr) == null) {
                Ticket dbTicket = ticketDAO.findTicketByPnr(pnr);
                if (dbTicket != null) {
                    Booking dbBooking = bookingDAO.findBookingById("BK-" + pnr);
                    bookingManager.recordBooking(dbTicket, dbBooking);
                }
            }

            double refund = reservationService.cancelTicket(pnr);
            ticketDAO.updateTicketStatus(pnr, STATUS_CANCELLED);
            passengerDAO.cancelPassengersByPnr(pnr);
            bookingDAO.updatePaymentStatusByPnr(pnr, "REFUNDED");

            // Sync any waiting-list promotions (including partially promoted multi-passenger tickets) to DB tables
            for (Ticket t : bookingManager.getAllTickets()) {
                boolean hasPromotedPassenger = false;
                for (Passenger p : t.getPassengerList()) {
                    if (p.getBookingStatus() != null && p.getBookingStatus().contains("PROMOTED")) {
                        hasPromotedPassenger = true;
                        passengerDAO.updatePassengerStatusAndSeat(p.getPassengerId(), p.getBookingStatus(), p.getAllocatedSeatNumber());
                    }
                }
                if (hasPromotedPassenger || (t.getBookingStatus() != null && t.getBookingStatus().contains("PROMOTED"))) {
                    ticketDAO.updateTicketStatus(t.getPnr(), t.getBookingStatus());
                }
            }

            System.out.println(">> [SUCCESS] Ticket for PNR " + pnr + " has been cancelled.");
            System.out.println(String.format(">> Refund Amount Credited: Rs. %.2f", refund));
            System.out.println(">> Any eligible waiting-list passengers have been promoted to confirmed seats.");
        } catch (InvalidCancellationException ice) {
            System.out.println(">> [Cancellation Error] " + ice.getMessage());
        }
    }

    private void handleViewWaitingList() {
        System.out.println("\n--- [ VIEW WAITING LIST QUEUE ] ---");
        String trainNumber = inputHandler.readNonEmptyString(TRAIN_NUMBER_PROMPT);
        waitingListManager.displayWaitingList(trainNumber);
    }

    private void handlePurgeEmptyWaitingLists() {
        System.out.println("\n--- [ PURGE EMPTY WAITING LISTS ] ---");
        int purged = waitingListManager.purgeEmptyWaitingLists();
        System.out.println(">> Removed " + purged + " empty waiting-list entr" + (purged == 1 ? "y" : "ies") + " from memory.");
    }

    private void handleRunTatkalSimulation() {
        System.out.println("\n--- [ RUN CONCURRENT TATKAL BOOKING RUSH SIMULATION ] ---");
        trainSearchManager.displayAllTrains();
        String trainNumber = inputHandler.readNonEmptyString("Enter Train Number for Tatkal Rush: ");
        int competitors = inputHandler.readInt("Enter number of concurrent passengers competing for Tatkal seats (2 to 10): ", 2, 10);

        simulationRunner.runSimulation(trainNumber, competitors);
    }

    // -------------------------------------------------------------
    // Admin Operations
    // -------------------------------------------------------------

    private void handleAdminSection() {
        System.out.println("\n--- [ ADMIN AUTHENTICATION ] ---");
        String username = inputHandler.readNonEmptyString("Enter Admin Username: ");
        String password = inputHandler.readNonEmptyString("Enter Admin Password: ");

        User adminUser = userDAO.findUserByUsername(username);
        if (adminUser == null || !adminUser.isAdmin() || !adminUser.verifyPassword(password)) {
            System.out.println(">> [Access Denied] Invalid credentials or insufficient administrative privileges.");
            return;
        }

        boolean adminSession = true;
        while (adminSession) {
            MenuManager.printAdminMenu(adminUser.getFullName());
            int choice = inputHandler.readInt("Select Admin Action (1-8): ", 1, 8);

            switch (choice) {
                case 1 -> handleAddTrain();
                case 2 -> trainSearchManager.displayAllTrains();
                case 3 -> handleUpdateTrain();
                case 4 -> handleViewAllBookingRecords();
                case 5 -> handleViewWaitingList();
                case 6 -> handleViewSeatMatrix();
                case 7 -> handlePurgeEmptyWaitingLists();
                case 8 -> {
                    adminSession = false;
                    System.out.println("Exiting Admin Menu.");
                }
                default -> System.out.println("Invalid admin action selected.");
            }
        }
    }

    private void handleAddTrain() {
        System.out.println("\n--- [ ADMIN: ADD NEW TRAIN SERVICE ] ---");
        String trainNum = inputHandler.readNonEmptyString(TRAIN_NUMBER_PROMPT);
        String trainName = inputHandler.readNonEmptyString("Enter Train Name: ").toUpperCase();
        String src = inputHandler.readNonEmptyString("Enter Source Station Code: ").toUpperCase();
        String dest = inputHandler.readNonEmptyString("Enter Destination Station Code: ").toUpperCase();
        double dist = inputHandler.readDouble("Enter Distance in KM: ", 50.0);
        String depTime = inputHandler.readNonEmptyString("Enter Departure Time (HH:MM): ");
        String arrTime = inputHandler.readNonEmptyString("Enter Arrival Time (HH:MM): ");
        double duration = inputHandler.readDouble("Enter Duration in Hours: ", 0.5);
        String days = inputHandler.readNonEmptyString("Enter Operating Days (e.g. DAILY): ").toUpperCase();

        int coaches = inputHandler.readInt("Enter Total Coaches (1-10): ", 1, 10);
        int seatsPerCoach = inputHandler.readInt("Enter Seats per Coach (4-12): ", 4, 12);
        int tatkalPercent = inputHandler.readInt("Enter Tatkal Quota Percentage (10-50): ", 10, 50);
        double baseFare = inputHandler.readDouble("Enter Base Fare (Rs): ", 100.0);

        Route route = new Route(src, dest, dist, new String[0]);
        TrainSchedule sched = new TrainSchedule(depTime, arrTime, duration, days);
        Train newTrain = new Train(trainNum, trainName, route, sched, coaches, seatsPerCoach, tatkalPercent, baseFare);

        trainSearchManager.addTrain(newTrain);
        trainDAO.saveTrain(newTrain);
        System.out.println(">> [Success] Train " + trainNum + " (" + trainName + ") added to active schedules.");
    }

    private void handleUpdateTrain() {
        System.out.println("\n--- [ ADMIN: UPDATE TRAIN INFORMATION ] ---");
        String trainNumber = inputHandler.readNonEmptyString("Enter Train Number to update: ");
        try {
            Train train = trainSearchManager.findTrainByNumber(trainNumber);
            System.out.println("Current Base Fare: Rs. " + train.getBaseFare());
            double newFare = inputHandler.readDouble("Enter New Base Fare (Rs): ", 100.0);
            train.setBaseFare(newFare);
            trainDAO.updateTrainFare(trainNumber, newFare);
            System.out.println(">> [Success] Base fare updated successfully for Train " + trainNumber);
        } catch (TrainNotFoundException tnfe) {
            System.out.println(ERROR_PREFIX + tnfe.getMessage());
        }
    }

    private void handleViewAllBookingRecords() {
        System.out.println("\n--- [ ADMIN: ALL BOOKING TRANSACTIONS ] ---");
        if (DatabaseConnection.tryConnect()) {
            List<Booking> dbBookings = bookingDAO.findAllBookings();
            String dbError = bookingDAO.getLastError();
            if (dbError != null) {
                System.out.println(">> [JDBC Error] Failed to fetch booking records from MySQL: " + dbError);
                return;
            }
            for (Booking b : dbBookings) {
                if (bookingManager.getBookingById(b.getBookingId()) == null) {
                    Ticket t = ticketDAO.findTicketByPnr(b.getPnr());
                    bookingManager.recordBooking(t, b);
                }
            }
            if (dbBookings.isEmpty()) {
                System.out.println("No booking records found in MySQL 'bookings' table.");
            } else {
                System.out.println("Fetched " + dbBookings.size() + " booking record(s) from MySQL 'bookings' table:");
                dbBookings.forEach(System.out::println);
                printAdminBookingSummary();
            }
            return;
        }

        String connErr = DatabaseConnection.getLastConnectionError();
        System.out.println(">> [JDBC Warning] MySQL database is offline ("
                + (connErr != null ? connErr : "connection unavailable")
                + "). Showing in-session records only:");
        List<Booking> sessionBookings = bookingManager.getAllBookings();
        if (sessionBookings.isEmpty()) {
            System.out.println("No booking records in current session.");
        } else {
            sessionBookings.forEach(System.out::println);
            printAdminBookingSummary();
        }
    }

    private void printAdminBookingSummary() {
        List<Ticket> activeTickets = bookingManager.getActiveTickets();
        double activeRevenue = BookingManager.sumTicketFares(activeTickets);
        List<String> seniors = bookingManager.getDistinctSeniorPassengers();
        List<Booking> topBookings = bookingManager.getTopBookingsPage(0, 1);
        System.out.println("--------------------------------------------------------------------------");
        System.out.println(String.format("Active (Non-Cancelled) Tickets: %d | Active Revenue: Rs. %.2f",
                activeTickets.size(), activeRevenue));
        if (!topBookings.isEmpty()) {
            Booking top = topBookings.get(0);
            System.out.println(String.format("Highest Fare Booking: %s (PNR %s, Rs. %.2f)",
                    top.getBookingId(), top.getPnr(), top.getTotalFare()));
        }
        if (!seniors.isEmpty()) {
            System.out.println("Senior Citizen Travelers: " + seniors);
        }
    }

    private void handleViewSeatMatrix() {
        System.out.println("\n--- [ ADMIN: VIEW SEAT MATRIX ] ---");
        String trainNum = inputHandler.readNonEmptyString(TRAIN_NUMBER_PROMPT);
        try {
            Train train = trainSearchManager.findTrainByNumber(trainNum);
            System.out.println("Seat Matrix for Train " + trainNum + ":");
            System.out.println(train.getSeatInventory().displaySeatMatrix());
        } catch (TrainNotFoundException tnfe) {
            System.out.println(ERROR_PREFIX + tnfe.getMessage());
        }
    }

    // -------------------------------------------------------------
    // File I/O Operations (Lectures 49-54)
    // -------------------------------------------------------------

    private void handleFileOperations() {
        while (true) {
            printFileOperationsMenu();
            int option = inputHandler.readInt("Select File Operation (1-6): ", 1, 6);
            if (!processFileOperation(option)) {
                break;
            }
        }
    }

    private void printFileOperationsMenu() {
        System.out.println("\n--- [ FILE IMPORT / EXPORT & REPORTS (LECTURES 49-54) ] ---");
        System.out.println("1. Export Ticket ERS to Text File & Create Byte-Stream Backup");
        System.out.println("2. Export All Trains to CSV (exports/trains.csv)");
        System.out.println("3. Import Trains from CSV into Collections");
        System.out.println("4. Export Booking History to CSV (exports/bookings.csv)");
        System.out.println("5. Parse Station Directory with StreamTokenizer");
        System.out.println("6. Return to Main Menu");
    }

    private boolean processFileOperation(int option) {
        switch (option) {
            case 1 -> exportTicket();
            case 2 -> exportTrains();
            case 3 -> importTrains();
            case 4 -> exportBookings();
            case 5 -> parseStationDirectory();
            case 6 -> {
                return false;
            }
            default -> System.out.println(">> [Invalid Option] Please select a valid option (1-6).");
        }
        return true;
    }

    private void exportTicket() {
        String pnr = inputHandler.readNonEmptyString("Enter PNR to export: ");
        Ticket ticket = reservationService.getTicketByPnr(pnr);
        if (ticket == null) {
            ticket = ticketDAO.findTicketByPnr(pnr);
        }
        if (ticket == null) {
            System.out.println(">> [Not Found] No ticket found for PNR: " + pnr);
            return;
        }

        String txtPath = "exports/ticket_" + pnr + ".txt";
        String bakPath = "exports/ticket_" + pnr + "_backup.dat";
        if (FilePersistenceManager.exportTicketToTextFile(ticket, txtPath)) {
            long copied = FilePersistenceManager.copyFileWithByteStreams(txtPath, bakPath);
            System.out.println(">> [Success] Exported ticket to " + txtPath);
            System.out.println(">> [Byte Stream Backup] Copied " + copied + " bytes to " + bakPath);
        }
    }

    private void exportTrains() {
        String csvPath = "exports/trains.csv";
        if (FilePersistenceManager.exportTrainsToCsv(trainSearchManager.getAllTrainsSortedByNumber(), csvPath)) {
            System.out.println(">> [Success] Trains exported to " + csvPath);
        }
    }

    private void importTrains() {
        String path = inputHandler.readNonEmptyString("Enter CSV file path to import (e.g. exports/trains.csv): ");
        int imported = FilePersistenceManager.importTrainsFromCsv(path, trainSearchManager, trainDAO);
        System.out.println(">> [Import Complete] Valid trains imported: " + imported);
    }

    private void exportBookings() {
        String csvPath = "exports/bookings.csv";
        if (FilePersistenceManager.exportBookingsToCsv(bookingManager.getAllBookings(), csvPath)) {
            System.out.println(">> [Success] Bookings exported to " + csvPath);
        }
    }

    private void parseStationDirectory() {
        String stationPath = "exports/stations.txt";
        FilePersistenceManager.writeSampleStationFile(stationPath);
        List<Station> stations = FilePersistenceManager.parseStationsWithStreamTokenizer(stationPath);
        System.out.println("\nParsed " + stations.size() + " stations via StreamTokenizer from " + stationPath + ":");
        stations.forEach(System.out::println);
    }
}
