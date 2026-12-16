package com.irctc.database;

import java.util.List;
import com.irctc.model.Passenger;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;

/**
 * Data Access Object for Passenger records.
 * Demonstrates:
 * 1. JDBC parameterized statements (Lectures 37-42)
 * 2. Multi-row ResultSet extraction using ArrayList<Passenger> (Lectures 16-19, 40-42, 47-48)
 * 3. Exception-safe resource handling and in-memory fallback.
 */
public class PassengerDAO {

    private final HashMap<String, ArrayList<Passenger>> inMemoryPassengerMap = new HashMap<>();

    public synchronized boolean savePassenger(Passenger p, String pnr) {
        if (p == null || pnr == null) {
            return false;
        }

        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) {
            addPassengerToMemoryCache(p, pnr);
            return true;
        }

        String sql = "INSERT INTO passengers (passenger_id, pnr, name, age, gender, berth_preference, allocated_seat, booking_status) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, p.getPassengerId());
            pstmt.setString(2, pnr);
            pstmt.setString(3, p.getName());
            pstmt.setInt(4, p.getAge());
            pstmt.setString(5, p.getGender());
            pstmt.setString(6, p.getBerthPreference());
            pstmt.setString(7, p.getAllocatedSeatNumber());
            pstmt.setString(8, p.getBookingStatus());

            int count = pstmt.executeUpdate();
            if (count > 0) {
                addPassengerToMemoryCache(p, pnr);
                return true;
            }
            return false;
        } catch (SQLException sqle) {
            System.out.println(">> [JDBC PassengerDAO Error] " + sqle.getMessage());
            return false;
        }
    }

    private void addPassengerToMemoryCache(Passenger p, String pnr) {
        ArrayList<Passenger> list = inMemoryPassengerMap.get(pnr);
        if (list == null) {
            list = new ArrayList<>();
            inMemoryPassengerMap.put(pnr, list);
        }
        list.add(p);
    }

    /**
     * Updates a passenger's booking status and allocated seat (e.g., on promotion or cancellation).
     */
    public synchronized boolean updatePassengerStatusAndSeat(String passengerId, String bookingStatus, String allocatedSeat) {
        if (passengerId == null || bookingStatus == null) {
            return false;
        }

        boolean updatedInMemory = false;
        for (ArrayList<Passenger> list : inMemoryPassengerMap.values()) {
            for (Passenger p : list) {
                if (passengerId.equals(p.getPassengerId())) {
                    p.setBookingStatus(bookingStatus);
                    p.setAllocatedSeatNumber(allocatedSeat != null ? allocatedSeat : "NONE");
                    updatedInMemory = true;
                }
            }
        }

        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) {
            return updatedInMemory;
        }

        String sql = "UPDATE passengers SET booking_status = ?, allocated_seat = ? WHERE passenger_id = ?";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, bookingStatus);
            pstmt.setString(2, allocatedSeat != null ? allocatedSeat : "NONE");
            pstmt.setString(3, passengerId);
            return pstmt.executeUpdate() > 0 || updatedInMemory;
        } catch (SQLException sqle) {
            System.out.println(">> [JDBC PassengerDAO Warning] " + sqle.getMessage());
            return updatedInMemory;
        }
    }

    /**
     * Marks all passengers for a cancelled PNR as CANCELLED with seat NONE in memory and DB.
     */
    public synchronized boolean cancelPassengersByPnr(String pnr) {
        if (pnr == null) {
            return false;
        }

        boolean updatedInMemory = false;
        ArrayList<Passenger> stored = inMemoryPassengerMap.get(pnr);
        if (stored != null) {
            for (Passenger p : stored) {
                p.setBookingStatus("CANCELLED");
                p.setAllocatedSeatNumber("NONE");
                p.setWaitingListNumber(0);
                updatedInMemory = true;
            }
        }

        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) {
            return updatedInMemory;
        }

        String sql = "UPDATE passengers SET booking_status = 'CANCELLED', allocated_seat = 'NONE' WHERE pnr = ?";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, pnr);
            return pstmt.executeUpdate() > 0 || updatedInMemory;
        } catch (SQLException sqle) {
            System.out.println(">> [JDBC PassengerDAO Warning] " + sqle.getMessage());
            return updatedInMemory;
        }
    }

    public synchronized List<Passenger> findPassengersByPnr(String pnr) {
        ArrayList<Passenger> result = new ArrayList<>();
        if (pnr == null) {
            return result;
        }

        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) {
            ArrayList<Passenger> stored = inMemoryPassengerMap.get(pnr);
            return (stored != null) ? stored : result;
        }

        String sql = "SELECT passenger_id, name, age, gender, berth_preference, allocated_seat, booking_status FROM passengers WHERE pnr = ? ORDER BY passenger_id";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, pnr);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    Passenger p = new Passenger(
                            rs.getString("passenger_id"),
                            rs.getString("name"),
                            rs.getInt("age"),
                            rs.getString("gender"),
                            rs.getString("berth_preference")
                    );
                    p.setAllocatedSeatNumber(rs.getString("allocated_seat"));
                    p.setBookingStatus(rs.getString("booking_status"));
                    result.add(p);
                }
            }
            if (!result.isEmpty()) {
                inMemoryPassengerMap.put(pnr, result);
            }
            return result;
        } catch (SQLException sqle) {
            System.out.println(">> [JDBC PassengerDAO Warning] " + sqle.getMessage());
        }

        ArrayList<Passenger> stored = inMemoryPassengerMap.get(pnr);
        return (stored != null) ? stored : result;
    }
}
