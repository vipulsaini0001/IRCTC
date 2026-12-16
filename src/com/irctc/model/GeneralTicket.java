package com.irctc.model;

import java.util.List;
import java.util.Iterator;

/**
 * GeneralTicket extends Ticket for standard general quota reservations.
 * Demonstrates:
 * 1. Inheritance and Polymorphism (Lectures 1-5)
 * 2. StringBuilder for receipt formatting (Lectures 6-9)
 * 3. Typed Collections and Iterators (Lectures 20-22, 47-48)
 */
public class GeneralTicket extends Ticket {

    private String quotaCategory; // e.g. "GENERAL", "LADIES", "SENIOR_CITIZEN"

    public GeneralTicket() {
        super();
        this.quotaCategory = "GENERAL";
    }

    public GeneralTicket(String pnr, String trainNumber, String journeyDate, List<Passenger> passengerList,
                         double totalFare, String bookingStatus, String quotaCategory) {
        super(pnr, trainNumber, journeyDate, passengerList, totalFare, bookingStatus);
        this.quotaCategory = (quotaCategory != null) ? quotaCategory : "GENERAL";
    }

    public String getQuotaCategory() {
        return quotaCategory;
    }

    public void setQuotaCategory(String quotaCategory) {
        this.quotaCategory = quotaCategory;
    }

    @Override
    public String getTicketType() {
        return "GENERAL (" + quotaCategory + ")";
    }

    @Override
    public void printTicketDetails() {
        StringBuilder sb = new StringBuilder();
        sb.append("========================================================================\n");
        sb.append("                   IRCTC ELECTRONIC RESERVATION SLIP (ERS)              \n");
        sb.append("                            [ GENERAL QUOTA ]                           \n");
        sb.append("========================================================================\n");
        sb.append(String.format("PNR Number      : %-20s | Quota Category      : %s\n", getPnr(), quotaCategory));
        sb.append(String.format("Train Number    : %-20s | Journey Date        : %s\n", getTrainNumber(), getJourneyDate()));
        sb.append(String.format("Booking Status  : %-20s | Total Fare Paid     : Rs. %.2f\n", getBookingStatus(), getTotalFare()));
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
