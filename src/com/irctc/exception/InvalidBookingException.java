package com.irctc.exception;

/**
 * Thrown when a booking request fails business validation rules.
 * Demonstrates exception propagation and multi-catch support (Lectures 10-12).
 */
public class InvalidBookingException extends ReservationException {

    private static final long serialVersionUID = 1L;

    public InvalidBookingException() {
        super("Invalid booking operation requested.");
    }

    public InvalidBookingException(String message) {
        super(message);
    }

    public InvalidBookingException(String message, Throwable cause) {
        super(message, cause);
    }
}
