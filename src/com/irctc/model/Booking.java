package com.irctc.model;

/**
 * Booking model representing a complete booking transaction record.
 * Demonstrates Object Association, Encapsulation, and String Formatting (Lectures 1-9).
 */
public class Booking {

    private String bookingId;
    private String pnr;
    private String userId;
    private String trainNumber;
    private String bookingDate;
    private double totalFare;
    private String paymentStatus; // "SUCCESS", "REFUNDED", "FAILED"
    private String transactionReference;

    public Booking() {
    }

    public Booking(String bookingId, String pnr, String userId, String trainNumber, String bookingDate,
                   double totalFare, String paymentStatus, String transactionReference) {
        this.bookingId = bookingId;
        this.pnr = pnr;
        this.userId = userId;
        this.trainNumber = trainNumber;
        this.bookingDate = bookingDate;
        this.totalFare = totalFare;
        this.paymentStatus = paymentStatus;
        this.transactionReference = transactionReference;
    }

    public String getBookingId() {
        return bookingId;
    }

    public void setBookingId(String bookingId) {
        this.bookingId = bookingId;
    }

    public String getPnr() {
        return pnr;
    }

    public void setPnr(String pnr) {
        this.pnr = pnr;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getTrainNumber() {
        return trainNumber;
    }

    public void setTrainNumber(String trainNumber) {
        this.trainNumber = trainNumber;
    }

    public String getBookingDate() {
        return bookingDate;
    }

    public void setBookingDate(String bookingDate) {
        this.bookingDate = bookingDate;
    }

    public double getTotalFare() {
        return totalFare;
    }

    public void setTotalFare(double totalFare) {
        this.totalFare = totalFare;
    }

    public String getPaymentStatus() {
        return paymentStatus;
    }

    public void setPaymentStatus(String paymentStatus) {
        this.paymentStatus = paymentStatus;
    }

    public String getTransactionReference() {
        return transactionReference;
    }

    public void setTransactionReference(String transactionReference) {
        this.transactionReference = transactionReference;
    }

    @Override
    public String toString() {
        return String.format("Booking ID: %-14s | PNR: %-10s | User: %-12s | Train: %-6s | Date: %-10s | Fare: Rs. %-8.2f | Status: %s",
                bookingId, pnr, userId, trainNumber, bookingDate, totalFare, paymentStatus);
    }
}
