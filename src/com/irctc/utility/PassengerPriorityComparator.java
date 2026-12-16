package com.irctc.utility;

import com.irctc.model.Passenger;
import java.util.Comparator;

/**
 * Comparator implementation to prioritize passengers by age (Senior Citizens first).
 * Demonstrates generic Comparator<Passenger> and sorting (Lectures 23-25, 47-48).
 */
public class PassengerPriorityComparator implements Comparator<Passenger> {

    @Override
    public int compare(Passenger p1, Passenger p2) {
        if (p1 == null || p2 == null) {
            return 0;
        }
        // Senior citizens (higher age) given preference: descending order
        if (p1.getAge() > p2.getAge()) {
            return -1;
        } else if (p1.getAge() < p2.getAge()) {
            return 1;
        } else {
            return p1.getName().compareTo(p2.getName());
        }
    }
}
