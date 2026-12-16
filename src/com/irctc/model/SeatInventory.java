package com.irctc.model;

/**
 * SeatInventory manages the seat layout and availability for a train.
 * Demonstrates:
 * 1. Multidimensional Arrays (Seat[][] seatMatrix) (Lectures 6-9)
 * 2. Synchronization and Intrinsic Locks to prevent Race Conditions (Lectures 30-31)
 * 3. Atomic seat allocation and deallocation.
 */
public class SeatInventory {

    // 2D Array representing Coaches (rows) and Seats per Coach (columns)
    private Seat[][] seatMatrix;
    private int totalCoaches;
    private int seatsPerCoach;
    private int totalTatkalSeats;
    private int totalGeneralSeats;

    // Intrinsic lock object for critical sections
    private final Object inventoryLock = new Object();

    public SeatInventory(int totalCoaches, int seatsPerCoach, int tatkalSeatPercentage) {
        this.totalCoaches = totalCoaches;
        this.seatsPerCoach = seatsPerCoach;
        this.seatMatrix = new Seat[totalCoaches][seatsPerCoach];
        initializeSeats(tatkalSeatPercentage);
    }

    /**
     * Initializes the 2D array of seats.
     * Demonstrates nested loops over 2D array (Lectures 6-9).
     */
    private void initializeSeats(int tatkalSeatPercentage) {
        String[] coachPrefixes = {"S1", "S2", "B1", "B2", "A1"};
        String[] berthTypes = {"LOWER", "MIDDLE", "UPPER", "LOWER", "MIDDLE", "UPPER", "SIDE_LOWER", "SIDE_UPPER"};

        int totalSeatsInTrain = totalCoaches * seatsPerCoach;
        int targetTatkalSeats = (totalSeatsInTrain * tatkalSeatPercentage) / 100;
        if (tatkalSeatPercentage > 0 && targetTatkalSeats == 0) {
            targetTatkalSeats = 1;
        }

        int tatkalCount = 0;
        int generalCount = 0;
        int seatIndex = 0;

        for (int i = 0; i < totalCoaches; i++) {
            String coachName = (i < coachPrefixes.length) ? coachPrefixes[i] : ("C" + (i + 1));
            String coachType = coachName.startsWith("A") ? "2A" : (coachName.startsWith("B") ? "3A" : "SL");

            for (int j = 0; j < seatsPerCoach; j++) {
                String seatNum = coachName + "-" + (j + 1);
                String berth = berthTypes[j % berthTypes.length];

                // Seats allocated to Tatkal quota based on calculated proportion
                boolean isTatkal = (seatIndex < targetTatkalSeats);
                seatIndex++;

                if (isTatkal) {
                    tatkalCount++;
                } else {
                    generalCount++;
                }

                seatMatrix[i][j] = new Seat(seatNum, coachType, berth, isTatkal);
            }
        }

        this.totalTatkalSeats = tatkalCount;
        this.totalGeneralSeats = generalCount;
    }

    /**
     * Thread-safe seat allocation preventing race conditions.
     * Demonstrates synchronized blocks and critical section protection (Lectures 30-31).
     */
    public Seat allocateSeat(String passengerId, boolean requestTatkal, String berthPreference) {
        synchronized (inventoryLock) {
            // First pass: Try to find an unbooked seat matching quota and berth preference
            for (int i = 0; i < totalCoaches; i++) {
                for (int j = 0; j < seatsPerCoach; j++) {
                    Seat seat = seatMatrix[i][j];
                    if (!seat.isBooked() && (seat.isTatkalQuota() == requestTatkal)) {
                        if (berthPreference != null && seat.getBerthType().equalsIgnoreCase(berthPreference)) {
                            seat.allocate(passengerId);
                            return seat;
                        }
                    }
                }
            }

            // Second pass: Allocate any available seat in the requested quota
            for (int i = 0; i < totalCoaches; i++) {
                for (int j = 0; j < seatsPerCoach; j++) {
                    Seat seat = seatMatrix[i][j];
                    if (!seat.isBooked() && (seat.isTatkalQuota() == requestTatkal)) {
                        seat.allocate(passengerId);
                        return seat;
                    }
                }
            }

            // If Tatkal was requested and no Tatkal seats left, or general seats full, return null
            return null;
        }
    }

    /**
     * Thread-safe seat deallocation upon cancellation.
     * Demonstrates synchronized methods (Lectures 30-31).
     */
    public synchronized boolean releaseSeat(String seatNumber) {
        if (seatNumber == null || seatNumber.equals("NONE")) {
            return false;
        }

        for (int i = 0; i < totalCoaches; i++) {
            for (int j = 0; j < seatsPerCoach; j++) {
                Seat seat = seatMatrix[i][j];
                if (seat.getSeatNumber().equalsIgnoreCase(seatNumber)) {
                    if (seat.isBooked()) {
                        seat.release();
                        return true;
                    }
                    return false;
                }
            }
        }
        return false;
    }

    /**
     * Marks a specific seat number as occupied when hydrating persisted DB bookings.
     */
    public synchronized boolean markSeatOccupied(String seatNumber, String passengerId) {
        if (seatNumber == null || seatNumber.equals("NONE")) {
            return false;
        }
        for (int i = 0; i < totalCoaches; i++) {
            for (int j = 0; j < seatsPerCoach; j++) {
                Seat seat = seatMatrix[i][j];
                if (seat.getSeatNumber().equalsIgnoreCase(seatNumber)) {
                    return seat.allocate(passengerId);
                }
            }
        }
        return false;
    }

    /**
     * Counts currently available seats in the General Quota.
     */
    public synchronized int getAvailableGeneralSeats() {
        int available = 0;
        for (int i = 0; i < totalCoaches; i++) {
            for (int j = 0; j < seatsPerCoach; j++) {
                Seat s = seatMatrix[i][j];
                if (!s.isBooked() && !s.isTatkalQuota()) {
                    available++;
                }
            }
        }
        return available;
    }

    /**
     * Counts currently available seats in the Tatkal Quota.
     */
    public synchronized int getAvailableTatkalSeats() {
        int available = 0;
        for (int i = 0; i < totalCoaches; i++) {
            for (int j = 0; j < seatsPerCoach; j++) {
                Seat s = seatMatrix[i][j];
                if (!s.isBooked() && s.isTatkalQuota()) {
                    available++;
                }
            }
        }
        return available;
    }

    public synchronized int getTotalAvailableSeats() {
        return getAvailableGeneralSeats() + getAvailableTatkalSeats();
    }

    public int getTotalSeats() {
        return totalCoaches * seatsPerCoach;
    }

    public int getTotalTatkalSeats() {
        return totalTatkalSeats;
    }

    public int getTotalGeneralSeats() {
        return totalGeneralSeats;
    }

    /**
     * Returns a formatted visualization of the 2D seat matrix.
     * Demonstrates StringBuffer and multidimensional array traversal (Lectures 6-9).
     */
    public String displaySeatMatrix() {
        StringBuffer sb = new StringBuffer();
        sb.append("=================== SEAT INVENTORY MATRIX ===================\n");
        for (int i = 0; i < totalCoaches; i++) {
            sb.append("Coach Row [").append(i + 1).append("]: ");
            for (int j = 0; j < seatsPerCoach; j++) {
                Seat s = seatMatrix[i][j];
                if (s.isBooked()) {
                    sb.append("[X]");
                } else if (s.isTatkalQuota()) {
                    sb.append("[T]");
                } else {
                    sb.append("[G]");
                }
                sb.append(" ");
            }
            sb.append("\n");
        }
        sb.append("Legend: [G]=Available General, [T]=Available Tatkal, [X]=Booked\n");
        sb.append("=============================================================");
        return sb.toString();
    }
}
