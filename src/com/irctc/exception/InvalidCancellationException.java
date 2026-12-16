package com.irctc.exception;

/**
 * Thrown when ticket cancellation is rejected (e.g. invalid PNR or already cancelled).
 * Demonstrates custom exception usage (Lectures 10-12).
 */
public class InvalidCancellationException extends ReservationException {

    private static final long serialVersionUID = 1L;
    private String pnr;

    public InvalidCancellationException(String pnr, String reason) {
        super("Cancellation failed for PNR [" + pnr + "]: " + reason);
        this.pnr = pnr;
    }

    /**
     * Chains this exception to an earlier underlying cause (e.g. the
     * ReservationException raised while looking up the train for this PNR),
     * so callers can walk the cause chain via getCause() for diagnosis
     * instead of losing the original failure reason.
     */
    public InvalidCancellationException(String pnr, String reason, Throwable cause) {
        super("Cancellation failed for PNR [" + pnr + "]: " + reason, cause);
        this.pnr = pnr;
    }

    public String getPnr() {
        return pnr;
    }
}
