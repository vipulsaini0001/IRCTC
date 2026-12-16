package com.irctc.service;

import java.util.List;
import com.irctc.exception.InvalidBookingException;
import com.irctc.exception.InvalidCancellationException;
import com.irctc.exception.InvalidPassengerException;
import com.irctc.exception.ReservationException;
import com.irctc.exception.TrainNotFoundException;
import com.irctc.model.Booking;
import com.irctc.model.BookingRequest;
import com.irctc.model.GeneralTicket;
import com.irctc.model.Passenger;
import com.irctc.model.Seat;
import com.irctc.model.TatkalTicket;
import com.irctc.model.Ticket;
import com.irctc.utility.FareCalculator;
import com.irctc.utility.PNRGenerator;

/**
 * Core business facade orchestrating train searches, seat reservations, cancellations, and waiting list.
 * Demonstrates:
 * 1. Facade Architectural Pattern and Loose Coupling (Lectures 1-5)
 * 2. Exception Propagation and Custom Exceptions (Lectures 10-12)
 * 3. Type-Safe Generic Collections (Lectures 16-22, 47-48)
 * 4. Thread-Safe synchronized execution (Lectures 30-31)
 */
public class ReservationService implements Reservable {

    private final TrainSearchManager trainSearchManager;
    private final BookingManager bookingManager;
    private final WaitingListManager waitingListManager;
    private final CancellationManager cancellationManager;

    public ReservationService(TrainSearchManager trainSearchManager, BookingManager bookingManager,
                              WaitingListManager waitingListManager) {
        this.trainSearchManager = trainSearchManager;
        this.bookingManager = bookingManager;
        this.waitingListManager = waitingListManager;
        this.cancellationManager = new CancellationManager(bookingManager, trainSearchManager, waitingListManager);
    }

    public TrainSearchManager getTrainSearchManager() {
        return trainSearchManager;
    }

    public BookingManager getBookingManager() {
        return bookingManager;
    }

    public WaitingListManager getWaitingListManager() {
        return waitingListManager;
    }

    public CancellationManager getCancellationManager() {
        return cancellationManager;
    }

    /**
     * Validates passenger records.
     * Demonstrates custom exception throwing (Lectures 10-12).
     */
    public void validatePassenger(Passenger passenger) throws InvalidPassengerException {
        if (passenger == null) {
            throw new InvalidPassengerException("Passenger object cannot be null.");
        }
        if (passenger.getName() == null || passenger.getName().trim().length() < 2) {
            throw new InvalidPassengerException("Passenger name must contain at least 2 characters.");
        }
        if (passenger.getAge() <= 0 || passenger.getAge() > 125) {
            throw new InvalidPassengerException("Passenger age must be between 1 and 125. Provided: " + passenger.getAge());
        }
        String gender = passenger.getGender();
        if (gender == null || (!gender.equalsIgnoreCase("M") && !gender.equalsIgnoreCase("F") && !gender.equalsIgnoreCase("O"))) {
            throw new InvalidPassengerException("Passenger gender must be 'M', 'F', or 'O'. Provided: " + gender);
        }
    }

    /**
     * Books a ticket based on the given BookingRequest.
     * Synchronized to guarantee atomicity across train inventory and booking registration.
     */
    @Override
    public synchronized Ticket bookTicket(BookingRequest request) throws ReservationException {
        List<Passenger> passengers = validateBookingRequest(request);
        Train train = trainSearchManager.findTrainByNumber(request.getTrainNumber());
        if (train == null) {
            throw new TrainNotFoundException(request.getTrainNumber(), "Selected train is not active or not found.");
        }

        boolean isTatkal = request.isTatkal();
        int waitlistCount = allocateSeats(train, passengers, isTatkal);
        String overallStatus = determineOverallStatus(waitlistCount, passengers.size());

        double distanceKm = (train.getRoute() != null) ? train.getRoute().getDistanceInKm() : 500.0;
        double totalFare = FareCalculator.calculateTotalFare(train.getBaseFare(), passengers, isTatkal, distanceKm);
        String pnr = PNRGenerator.generatePNR();
        Ticket ticket = createTicket(request, train, passengers, isTatkal, totalFare, overallStatus, pnr);

        String bookingId = "BK-" + pnr; // PNR is unique, so concurrent bookings cannot overwrite one another.
        String username = (request.getUser() != null) ? request.getUser().getUsername() : "GUEST";
        Booking booking = new Booking(bookingId, pnr, username, train.getTrainNumber(),
                request.getJourneyDate(), totalFare, "SUCCESS", "TXN-" + System.nanoTime() % 100000000L);
        bookingManager.recordBooking(ticket, booking);
        return ticket;
    }

    private List<Passenger> validateBookingRequest(BookingRequest request) throws ReservationException {
        if (request == null) {
            throw new InvalidBookingException("BookingRequest cannot be null.");
        }
        List<Passenger> passengers = request.getPassengerList();
        if (passengers == null || passengers.isEmpty()) {
            throw new InvalidBookingException("At least one passenger is required to book a ticket.");
        }
        for (int i = 0; i < passengers.size(); i++) {
            validatePassenger(passengers.get(i));
        }
        return passengers;
    }

    private int allocateSeats(Train train, List<Passenger> passengers, boolean isTatkal) {
        int waitlistCount = 0;
        for (int i = 0; i < passengers.size(); i++) {
            Passenger p = passengers.get(i);
            Seat allocatedSeat = train.getSeatInventory().allocateSeat(
                    p.getPassengerId(),
                    isTatkal,
                    p.getBerthPreference()
            );

            if (allocatedSeat != null) {
                p.setAllocatedSeatNumber(allocatedSeat.getSeatNumber());
                p.setBookingStatus(isTatkal ? "TATKAL_CONFIRMED" : "CONFIRMED");
            } else {
                waitingListManager.addToWaitingList(train.getTrainNumber(), p);
                waitlistCount++;
            }
        }
        return waitlistCount;
    }

    private String determineOverallStatus(int waitlistCount, int passengerCount) {
        if (waitlistCount == passengerCount) {
            return "WAITING_LIST";
        }
        return waitlistCount > 0 ? "PARTIALLY_CONFIRMED" : "CONFIRMED";
    }

    private Ticket createTicket(BookingRequest request, Train train, List<Passenger> passengers,
                                boolean isTatkal, double totalFare, String overallStatus, String pnr) {
        if (isTatkal) {
            double distanceKm = (train.getRoute() != null) ? train.getRoute().getDistanceInKm() : 500.0;
            double distanceMultiplier = (distanceKm > 500) ? 1.2 : 1.0;
            double adjustedBaseFare = train.getBaseFare() * distanceMultiplier;
            double surchargePerPassenger = Math.max(FareCalculator.MIN_TATKAL_SURCHARGE,
                    adjustedBaseFare * FareCalculator.TATKAL_SURCHARGE_PERCENT);
            double tatkalSurcharge = surchargePerPassenger * passengers.size();
            return new TatkalTicket(pnr, train.getTrainNumber(), request.getJourneyDate(),
                    passengers, totalFare, overallStatus, tatkalSurcharge,
                    request.getIdProofType(), request.getIdProofNumber());
        }
        return new GeneralTicket(pnr, train.getTrainNumber(), request.getJourneyDate(),
                passengers, totalFare, overallStatus, "GENERAL");
    }

    /**
     * Cancels a ticket by PNR.
     */
    @Override
    public double cancelTicket(String pnr) throws InvalidCancellationException {
        return cancellationManager.cancelTicket(pnr);
    }

    /**
     * Finds a ticket by PNR.
     */
    @Override
    public Ticket getTicketByPnr(String pnr) {
        return bookingManager.getTicketByPnr(pnr);
    }

    /**
     * Gets user booking history.
     */
    @Override
    public List<Booking> getUserBookings(String username) {
        return bookingManager.getBookingsByUser(username);
    }
}
