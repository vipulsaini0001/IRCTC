package com.irctc.model;

import java.util.List;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Objects;

/**
 * Abstract base class representing a booked Railway Ticket.
 * Demonstrates:
 * 1. Abstraction and Inheritance (Lectures 1-5)
 * 2. Generic Collections (ArrayList<Passenger>) and diamond operator (Lectures 16-19, 47-48)
 * 3. Generic Comparable<Ticket> interface implementation (Lectures 23-25, 47-48)
 */
public abstract class Ticket implements Comparable<Ticket> {

    private String pnr;
    private String trainNumber;
    private String journeyDate;
    private List<Passenger> passengerList;
    private double totalFare;
    private String bookingStatus; // "CONFIRMED", "WAITING_LIST", "CANCELLED"
    private long bookingTimestamp;

    protected Ticket() {
        this.passengerList = new ArrayList<>();
        this.bookingTimestamp = System.currentTimeMillis();
    }

    protected Ticket(String pnr, String trainNumber, String journeyDate, List<Passenger> passengerList, double totalFare, String bookingStatus) {
        this.pnr = pnr;
        this.trainNumber = trainNumber;
        this.journeyDate = journeyDate;
        this.passengerList = (passengerList != null) ? passengerList : new ArrayList<>();
        this.totalFare = totalFare;
        this.bookingStatus = bookingStatus;
        this.bookingTimestamp = System.currentTimeMillis();
    }

    public String getPnr() {
        return pnr;
    }

    public void setPnr(String pnr) {
        this.pnr = pnr;
    }

    public String getTrainNumber() {
        return trainNumber;
    }

    public void setTrainNumber(String trainNumber) {
        this.trainNumber = trainNumber;
    }

    public String getJourneyDate() {
        return journeyDate;
    }

    public void setJourneyDate(String journeyDate) {
        this.journeyDate = journeyDate;
    }

    public List<Passenger> getPassengerList() {
        return passengerList;
    }

    public void setPassengerList(List<Passenger> passengerList) {
        this.passengerList = (passengerList != null) ? passengerList : new ArrayList<>();
    }

    public double getTotalFare() {
        return totalFare;
    }

    public void setTotalFare(double totalFare) {
        this.totalFare = totalFare;
    }

    public String getBookingStatus() {
        return bookingStatus;
    }

    public void setBookingStatus(String bookingStatus) {
        this.bookingStatus = bookingStatus;
    }

    public long getBookingTimestamp() {
        return bookingTimestamp;
    }

    public void setBookingTimestamp(long bookingTimestamp) {
        this.bookingTimestamp = bookingTimestamp;
    }

    public void addPassenger(Passenger passenger) {
        if (passenger != null) {
            this.passengerList.add(passenger);
        }
    }

    // Abstract methods to be implemented by subclasses
    public abstract String getTicketType();

    public abstract void printTicketDetails();

    /**
     * Implementation of Comparable<Ticket> (Lectures 23-25, 47-48).
     * Compares tickets based on booking timestamp, then PNR.
     */
    @Override
    public int compareTo(Ticket other) {
        Objects.requireNonNull(other, "other");
        int timestampComparison = Long.compare(this.bookingTimestamp, other.bookingTimestamp);
        return (timestampComparison == 0)
                ? Comparator.nullsFirst(String::compareTo).compare(this.pnr, other.pnr)
                : timestampComparison;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof Ticket)) {
            return false;
        }
        Ticket other = (Ticket) obj;
        return this.bookingTimestamp == other.bookingTimestamp
                && Objects.equals(this.pnr, other.pnr);
    }

    @Override
    public int hashCode() {
        return Objects.hash(bookingTimestamp, pnr);
    }

    @Override
    public String toString() {
        return "PNR: " + pnr + " | Train: " + trainNumber + " | Date: " + journeyDate
                + " | Passengers: " + passengerList.size() + " | Status: " + bookingStatus + " | Fare: Rs. " + totalFare;
    }
}
