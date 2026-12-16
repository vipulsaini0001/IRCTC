package com.irctc.exception;

/**
 * Base checked exception class for all IRCTC reservation-related exceptions.
 * Demonstrates inheritance and custom checked exceptions (Lectures 10-12).
 */
public class ReservationException extends Exception {

    private static final long serialVersionUID = 1L;

    public ReservationException() {
        super("An error occurred during the railway reservation process.");
    }

    public ReservationException(String message) {
        super(message);
    }

    public ReservationException(String message, Throwable cause) {
        super(message, cause);
    }
}
