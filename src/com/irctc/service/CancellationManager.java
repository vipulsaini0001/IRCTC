package com.irctc.service;

import java.util.List;
import com.irctc.exception.InvalidCancellationException;
import com.irctc.exception.ReservationException;
import com.irctc.model.Booking;
import com.irctc.model.Passenger;
import com.irctc.model.Seat;
import com.irctc.model.Ticket;

/**
 * CancellationManager handles ticket cancellation, seat release, and waiting list promotion.
 * Demonstrates:
 * 1. Business Logic and Exception Handling (Lectures 10-12)
 * 2. Waiting List Promotion Mechanism (FIFO queue processing)
 * 3. Synchronization on inventory release (Lectures 30-31)
 */
public class CancellationManager {

    private static final String STATUS_CANCELLED = "CANCELLED";

    private final BookingManager bookingManager;
    private final TrainSearchManager trainSearchManager;
    private final WaitingListManager waitingListManager;

    public CancellationManager(BookingManager bookingManager, TrainSearchManager trainSearchManager, WaitingListManager waitingListManager) {
        this.bookingManager = bookingManager;
        this.trainSearchManager = trainSearchManager;
        this.waitingListManager = waitingListManager;
    }

    /**
     * Cancels a ticket by PNR, calculates refund, releases seats, and promotes eligible waiting-list passengers.
     * Demonstrates custom exception throwing and propagation (Lectures 10-12).
     */
    public synchronized double cancelTicket(String pnr) throws InvalidCancellationException {
        Ticket ticket = getTicketForCancellation(pnr);
        Train train = getTrainForTicket(pnr, ticket);
        WaitingList waitingList = waitingListManager.getOrCreateWaitingList(train.getTrainNumber());
        int releasedSeatsCount = cancelPassengers(ticket.getPassengerList(), train, waitingList);

        // Mark ticket and corresponding booking as cancelled
        ticket.setBookingStatus(STATUS_CANCELLED);
        markBookingRefunded(pnr);

        // Promote waiting list passengers for each released seat
        promoteWaitingListPassengers(train, releasedSeatsCount);

        return calculateRefund(ticket);
    }

    private Ticket getTicketForCancellation(String pnr) throws InvalidCancellationException {
        if (pnr == null || pnr.isBlank()) {
            throw new InvalidCancellationException(pnr, "PNR cannot be empty.");
        }

        Ticket ticket = bookingManager.getTicketByPnr(pnr);
        if (ticket == null) {
            throw new InvalidCancellationException(pnr, "No booking record found for the provided PNR.");
        }
        if (STATUS_CANCELLED.equalsIgnoreCase(ticket.getBookingStatus())) {
            throw new InvalidCancellationException(pnr, "This ticket has already been cancelled.");
        }
        return ticket;
    }

    private Train getTrainForTicket(String pnr, Ticket ticket) throws InvalidCancellationException {
        String trainNumber = ticket.getTrainNumber();
        try {
            return trainSearchManager.findTrainByNumber(trainNumber);
        } catch (ReservationException re) {
            // Exception chaining: preserve the original cause instead of discarding it,
            // so it remains available via getCause() for debugging/logging.
            throw new InvalidCancellationException(pnr, "Associated train " + trainNumber + " not found.", re);
        }
    }

    private int cancelPassengers(List<Passenger> passengers, Train train, WaitingList waitingList) {
        int releasedSeatsCount = 0;
        for (Passenger passenger : passengers) {
            String seatNumber = passenger.getAllocatedSeatNumber();

            if (seatNumber != null && !seatNumber.equals("NONE")) {
                if (train.getSeatInventory().releaseSeat(seatNumber)) {
                    releasedSeatsCount++;
                }
            } else {
                waitingList.removePassenger(passenger);
            }
            passenger.setBookingStatus(STATUS_CANCELLED);
            passenger.setAllocatedSeatNumber("NONE");
            passenger.setWaitingListNumber(0);
        }
        return releasedSeatsCount;
    }

    private void markBookingRefunded(String pnr) {
        List<Booking> allBookings = bookingManager.getAllBookings();
        for (Booking booking : allBookings) {
            if (pnr.equalsIgnoreCase(booking.getPnr())) {
                booking.setPaymentStatus("REFUNDED");
                break;
            }
        }
    }

    private double calculateRefund(Ticket ticket) {
        double refundRate = "TATKAL".equalsIgnoreCase(ticket.getTicketType()) ? 0.50 : 0.80;
        return ticket.getTotalFare() * refundRate;
    }

    /**
     * Promotes waiting list passengers when seats become available.
     * Demonstrates Queue polling and state transition.
     * Guarantees that cancelled passengers are never promoted.
     */
    private void promoteWaitingListPassengers(Train train, int seatSlotsAvailable) {
        if (seatSlotsAvailable <= 0) {
            return;
        }

        while (seatSlotsAvailable > 0) {
            Passenger waitlistedPassenger = waitingListManager.promoteNextPassenger(train.getTrainNumber());
            if (waitlistedPassenger == null) {
                break; // No more waiting list passengers
            }

            // Ensure cancelled passengers never get promoted accidentally
            if (!STATUS_CANCELLED.equalsIgnoreCase(waitlistedPassenger.getBookingStatus())) {
                Seat allocatedSeat = train.getSeatInventory().allocateSeat(
                        waitlistedPassenger.getPassengerId(),
                        false, // Allocate in general quota
                        waitlistedPassenger.getBerthPreference()
                );

                if (allocatedSeat != null) {
                    waitlistedPassenger.setBookingStatus("CONFIRMED (PROMOTED)");
                    waitlistedPassenger.setAllocatedSeatNumber(allocatedSeat.getSeatNumber());
                    waitlistedPassenger.setWaitingListNumber(0);
                    seatSlotsAvailable--;

                    updateTicketStatusForPassenger(waitlistedPassenger);

                    System.out.println(">> [PROMOTION ALERT] Passenger " + waitlistedPassenger.getName()
                            + " (ID: " + waitlistedPassenger.getPassengerId()
                            + ") has been PROMOTED from Waiting List to Confirmed Seat: "
                            + allocatedSeat.getSeatNumber());
                } else {
                    waitingListManager.addToWaitingList(train.getTrainNumber(), waitlistedPassenger);
                    break;
                }
            }
        }
    }

    /**
     * Updates ticket status when a passenger on a waitlisted ticket is promoted.
     */
    private void updateTicketStatusForPassenger(Passenger promotedPassenger) {
        if (bookingManager == null || promotedPassenger == null) {
            return;
        }
        Ticket ticket = findTicketForPassenger(promotedPassenger);
        if (ticket == null) {
            return;
        }

        List<Passenger> passengers = ticket.getPassengerList();
        boolean anyWaiting = hasPassengerStatus(passengers, "WAITING_LIST", true);
        boolean anyConfirmed = hasPassengerStatus(passengers, "CONFIRMED", false);

        if (!anyWaiting && anyConfirmed) {
            ticket.setBookingStatus("CONFIRMED (PROMOTED)");
        } else if (anyWaiting && anyConfirmed) {
            ticket.setBookingStatus("PARTIALLY_CONFIRMED");
        }
    }

    private Ticket findTicketForPassenger(Passenger passenger) {
        for (Ticket ticket : bookingManager.getAllTickets()) {
            List<Passenger> passengers = ticket.getPassengerList();
            if (passengers != null && passengers.contains(passenger)) {
                return ticket;
            }
        }
        return null;
    }

    private boolean hasPassengerStatus(List<Passenger> passengers, String marker, boolean matchPrefix) {
        for (Passenger passenger : passengers) {
            String status = passenger.getBookingStatus();
            if (status != null && (matchPrefix ? status.startsWith(marker) : status.contains(marker))) {
                return true;
            }
        }
        return false;
    }
}
