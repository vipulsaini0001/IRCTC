package com.irctc.exception;

/**
 * Thrown when requested seats (Confirmed or Tatkal) are unavailable.
 * Demonstrates domain exception design (Lectures 10-12).
 */
public class SeatUnavailableException extends ReservationException {

    private static final long serialVersionUID = 1L;
    private String trainNumber;
    private String quotaType;

    public SeatUnavailableException(String trainNumber, String quotaType) {
        super("No seats available for Train " + trainNumber + " under quota: " + quotaType);
        this.trainNumber = trainNumber;
        this.quotaType = quotaType;
    }

    public SeatUnavailableException(String message) {
        super(message);
    }

    public String getTrainNumber() {
        return trainNumber;
    }

    public String getQuotaType() {
        return quotaType;
    }
}
