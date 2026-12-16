package com.irctc.utility;

import com.irctc.service.Train;
import java.util.Comparator;

/**
 * Comparator implementation to sort Train objects by their base fare.
 * Demonstrates generic Comparator<Train> interface (Lectures 23-25, 47-48).
 */
public class TrainFareComparator implements Comparator<Train> {

    @Override
    public int compare(Train t1, Train t2) {
        if (t1 == null || t2 == null) {
            return 0;
        }
        if (t1.getBaseFare() < t2.getBaseFare()) {
            return -1;
        } else if (t1.getBaseFare() > t2.getBaseFare()) {
            return 1;
        } else {
            return t1.getTrainName().compareTo(t2.getTrainName());
        }
    }
}
