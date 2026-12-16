package com.irctc.concurrency;

import com.irctc.exception.ReservationException;
import com.irctc.model.BookingRequest;
import com.irctc.model.Ticket;
import com.irctc.service.ReservationService;

/**
 * BookingConsumer processes reservation requests concurrently from the BookingProcessor.
 * Demonstrates:
 * 1. Runnable implementation (Lectures 26-27)
 * 2. Inter-Thread Communication consumption (Lectures 32-33)
 * 3. Exception Handling during concurrent processing (Lectures 10-12)
 */
public class BookingConsumer implements Runnable {

    private String consumerName;
    private BookingProcessor processor;
    private ReservationService reservationService;

    public BookingConsumer(String consumerName, BookingProcessor processor, ReservationService reservationService) {
        this.consumerName = consumerName;
        this.processor = processor;
        this.reservationService = reservationService;
    }

    @Override
    public void run() {
        System.out.println(">> [CONSUMER STARTED] " + consumerName + " listening for incoming booking requests...");

        while (!Thread.currentThread().isInterrupted()) {
            try {
                BookingRequest req = processor.consume();
                if (req == null) {
                    // Buffer shutdown and empty
                    break;
                }

                // Process booking atomically via ReservationService
                try {
                    Ticket ticket = reservationService.bookTicket(req);
                    System.out.println(">> [BOOKING SUCCESS] " + consumerName + " allocated PNR: "
                            + ticket.getPnr() + " | Status: " + ticket.getBookingStatus()
                            + " | User: " + (req.getUser() != null ? req.getUser().getUsername() : "GUEST"));
                } catch (ReservationException re) {
                    System.out.println(">> [BOOKING REJECTED] " + consumerName + " failed for Request ID: "
                            + req.getRequestId() + " -> Reason: " + re.getMessage());
                }

                // Small processing delay
                Thread.sleep(100);

            } catch (InterruptedException ie) {
                System.out.println(">> [CONSUMER INTERRUPTED] " + consumerName + " stopping.");
                Thread.currentThread().interrupt();
                break;
            }
        }

        System.out.println(">> [CONSUMER FINISHED] " + consumerName + " terminated.");
    }
}
