package com.irctc.model;

/**
 * Seat model representing an individual berth in a coach.
 * Demonstrates Encapsulation and State Management (Lectures 1-5).
 */
public class Seat {

    private String seatNumber; // e.g. "B1-21"
    private String coachType;  // "3A", "2A", "SL"
    private String berthType;  // "LOWER", "MIDDLE", "UPPER", "SIDE_LOWER", "SIDE_UPPER"
    private boolean isTatkalQuota;
    private boolean isBooked;
    private String bookedPassengerId;

    public Seat() {
        this.isBooked = false;
        this.bookedPassengerId = null;
    }

    public Seat(String seatNumber, String coachType, String berthType, boolean isTatkalQuota) {
        this.seatNumber = seatNumber;
        this.coachType = coachType;
        this.berthType = berthType;
        this.isTatkalQuota = isTatkalQuota;
        this.isBooked = false;
        this.bookedPassengerId = null;
    }

    public String getSeatNumber() {
        return seatNumber;
    }

    public void setSeatNumber(String seatNumber) {
        this.seatNumber = seatNumber;
    }

    public String getCoachType() {
        return coachType;
    }

    public void setCoachType(String coachType) {
        this.coachType = coachType;
    }

    public String getBerthType() {
        return berthType;
    }

    public void setBerthType(String berthType) {
        this.berthType = berthType;
    }

    public boolean isTatkalQuota() {
        return isTatkalQuota;
    }

    public void setTatkalQuota(boolean tatkalQuota) {
        isTatkalQuota = tatkalQuota;
    }

    public boolean isBooked() {
        return isBooked;
    }

    public void setBooked(boolean booked) {
        isBooked = booked;
    }

    public String getBookedPassengerId() {
        return bookedPassengerId;
    }

    public void setBookedPassengerId(String bookedPassengerId) {
        this.bookedPassengerId = bookedPassengerId;
    }

    /**
     * Allocates this seat to the specified passenger.
     */
    public boolean allocate(String passengerId) {
        if (!this.isBooked) {
            this.isBooked = true;
            this.bookedPassengerId = passengerId;
            return true;
        }
        return false;
    }

    /**
     * Releases this seat when a booking is cancelled.
     */
    public void release() {
        this.isBooked = false;
        this.bookedPassengerId = null;
    }

    @Override
    public String toString() {
        return seatNumber + " [" + coachType + " - " + berthType + " | Quota: " + (isTatkalQuota ? "TATKAL" : "GENERAL")
                + " | " + (isBooked ? "BOOKED (" + bookedPassengerId + ")" : "AVAILABLE") + "]";
    }
}
