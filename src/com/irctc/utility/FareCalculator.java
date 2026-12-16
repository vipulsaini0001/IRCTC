package com.irctc.utility;

import java.util.List;
import com.irctc.model.Passenger;
import java.util.Iterator;

/**
 * Utility class to compute railway journey fares.
 * Demonstrates:
 * 1. Method Overloading (Compile-time Polymorphism) (Lectures 1-5)
 * 2. Wrapper Classes (Double, Integer) (Lectures 6-9)
 * 3. Typed Collections and Iterators (Lectures 20-22, 47-48)
 */
public class FareCalculator {

    public static final double TATKAL_SURCHARGE_PERCENT = 0.30; // 30% surcharge
    public static final double MIN_TATKAL_SURCHARGE = 150.0;
    public static final double SENIOR_CITIZEN_DISCOUNT_PERCENT = 0.40; // 40% discount for seniors
    public static final double RESERVATION_FEE = 40.0;
    public static final double SUPERFAST_SURCHARGE = 30.0;

    /**
     * Overloaded method 1: Basic fare calculation for passenger count.
     */
    public static double calculateFare(double baseFare, int passengerCount) {
        return (baseFare + RESERVATION_FEE) * passengerCount;
    }

    /**
     * Overloaded method 2: Basic fare calculation with Tatkal flag.
     */
    public static double calculateFare(double baseFare, int passengerCount, boolean isTatkal) {
        double perTicketFare = baseFare + RESERVATION_FEE;
        if (isTatkal) {
            double surcharge = Math.max(MIN_TATKAL_SURCHARGE, baseFare * TATKAL_SURCHARGE_PERCENT);
            perTicketFare += surcharge;
        }
        return perTicketFare * passengerCount;
    }

    /**
     * Overloaded method 3: Comprehensive fare calculation inspecting passenger demographics.
     * Demonstrates Wrapper classes, Generics, and Iterator traversal (Lectures 6-9, 20-22, 47-48).
     */
    public static double calculateTotalFare(double baseFare, List<Passenger> passengerList, boolean isTatkal, double distanceKm) {
        if (passengerList == null || passengerList.isEmpty()) {
            return 0.0;
        }

        double distanceMultiplier = (distanceKm > 500) ? 1.2 : 1.0;
        double adjustedBaseFare = baseFare * distanceMultiplier;

        double grandTotal = 0.0;
        Iterator<Passenger> it = passengerList.iterator();

        while (it.hasNext()) {
            Passenger p = it.next();
            double passengerFare = adjustedBaseFare;

            // Apply senior citizen concession if applicable and not Tatkal
            // Note: IRCTC rules state no concessions in Tatkal quota
            if (!isTatkal && p.isSeniorCitizen()) {
                double discount = passengerFare * SENIOR_CITIZEN_DISCOUNT_PERCENT;
                passengerFare -= discount;
            }

            // Apply Tatkal surcharge if applicable
            if (isTatkal) {
                double tatkalExtra = Math.max(MIN_TATKAL_SURCHARGE, adjustedBaseFare * TATKAL_SURCHARGE_PERCENT);
                passengerFare += tatkalExtra;
            }

            // Add standard charges
            passengerFare += RESERVATION_FEE + SUPERFAST_SURCHARGE;
            grandTotal += passengerFare;
        }

        // Round to 2 decimal places using wrapper Double
        Double roundedTotal = Double.valueOf(Math.round(grandTotal * 100.0) / 100.0);
        return roundedTotal.doubleValue();
    }
}
