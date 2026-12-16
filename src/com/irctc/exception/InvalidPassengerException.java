package com.irctc.exception;

/**
 * Thrown when passenger validation fails (e.g., negative age, empty name, invalid ID).
 * Demonstrates custom exception hierarchy (Lectures 10-12).
 */
public class InvalidPassengerException extends ReservationException {

    private static final long serialVersionUID = 1L;

    public InvalidPassengerException() {
        super("Invalid passenger details provided.");
    }

    public InvalidPassengerException(String message) {
        super(message);
    }
}
