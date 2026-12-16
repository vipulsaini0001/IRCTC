package com.irctc.exception;

/**
 * Thrown when a queried train number or route cannot be found in the system.
 * Demonstrates exception handling and propagation (Lectures 10-12).
 */
public class TrainNotFoundException extends ReservationException {

    private static final long serialVersionUID = 1L;
    private String trainIdentifier;

    public TrainNotFoundException(String trainIdentifier) {
        super("Train not found with identifier: " + trainIdentifier);
        this.trainIdentifier = trainIdentifier;
    }

    public TrainNotFoundException(String trainIdentifier, String customMessage) {
        super(customMessage + " (Train: " + trainIdentifier + ")");
        this.trainIdentifier = trainIdentifier;
    }

    public String getTrainIdentifier() {
        return trainIdentifier;
    }
}
