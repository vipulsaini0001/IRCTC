package com.irctc.model;

import java.util.List;
import java.util.Iterator;

/**
 * TatkalTicket extends Ticket to encapsulate Tatkal-specific booking rules.
 * Demonstrates:
 * 1. Inheritance, Abstract Method Implementation, Polymorphism (Lectures 1-5)
 * 2. StringBuilder for receipt formatting (Lectures 6-9)
 * 3. Typed Collections and Iterators (Lectures 20-22, 47-48)
 */
public class TatkalTicket extends Ticket {

    private double tatkalCharges;
    private String idProofType;   // "AADHAAR", "PAN", "VOTER_ID", "PASSPORT"
    private String idProofNumber;
    private String bookingTimeWindow;

    public TatkalTicket() {
        super();
        this.bookingTimeWindow = "10:00 AM (Tatkal Window)";
    }

    public TatkalTicket(String pnr, String trainNumber, String journeyDate, List<Passenger> passengerList,
                        double totalFare, String bookingStatus, double tatkalCharges,
                        String idProofType, String idProofNumber) {
        super(pnr, trainNumber, journeyDate, passengerList, totalFare, bookingStatus);
        this.tatkalCharges = tatkalCharges;
        this.idProofType = idProofType;
        this.idProofNumber = idProofNumber;
        this.bookingTimeWindow = "10:00 AM (Tatkal Window)";
    }

    public double getTatkalCharges() {
        return tatkalCharges;
    }

    public void setTatkalCharges(double tatkalCharges) {
        this.tatkalCharges = tatkalCharges;
    }

    public String getIdProofType() {
        return idProofType;
    }

    public void setIdProofType(String idProofType) {
        this.idProofType = idProofType;
    }

    public String getIdProofNumber() {
        return idProofNumber;
    }

    public void setIdProofNumber(String idProofNumber) {
        this.idProofNumber = idProofNumber;
    }

    public String getBookingTimeWindow() {
        return bookingTimeWindow;
    }

    public void setBookingTimeWindow(String bookingTimeWindow) {
        this.bookingTimeWindow = bookingTimeWindow;
    }

    @Override
    public String getTicketType() {
        return "TATKAL";
    }

    @Override
    public void printTicketDetails() {
        StringBuilder sb = new StringBuilder();
        sb.append("========================================================================\n");
        sb.append("                   IRCTC ELECTRONIC RESERVATION SLIP (ERS)              \n");
        sb.append("                             [ TATKAL QUOTA ]                           \n");
        sb.append("========================================================================\n");
        sb.append(String.format("PNR Number      : %-20s | Booking Time Window : %s\n", getPnr(), bookingTimeWindow));
        sb.append(String.format("Train Number    : %-20s | Journey Date        : %s\n", getTrainNumber(), getJourneyDate()));
        sb.append(String.format("Booking Status  : %-20s | ID Proof Required   : %s (%s)\n", getBookingStatus(), idProofType, idProofNumber));
        sb.append(String.format("Tatkal Surcharge: Rs. %-16.2f | Total Fare Paid     : Rs. %.2f\n", tatkalCharges, getTotalFare()));
        sb.append("------------------------------------------------------------------------\n");
        sb.append("PASSENGER DETAILS:\n");
        sb.append(String.format("%-8s | %-16s | %-6s | %-3s | %-12s | %-16s | %-8s\n",
                "ID", "NAME", "AGE", "SEX", "BERTH PREF", "CURRENT STATUS", "SEAT NO"));
        sb.append("------------------------------------------------------------------------\n");

        Iterator<Passenger> iterator = getPassengerList().iterator();
        while (iterator.hasNext()) {
            Passenger p = iterator.next();
            sb.append(p.toString()).append("\n");
        }

        sb.append("========================================================================\n");
        sb.append("Note: Valid original ID proof must be carried during journey.\n");
        sb.append("========================================================================\n");

        System.out.println(sb.toString());
    }
}
