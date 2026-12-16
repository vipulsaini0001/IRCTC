package com.irctc.database;

import java.util.List;
import com.irctc.model.Booking;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;

/**
 * Data Access Object for Booking transactions.
 * Demonstrates:
 * 1. JDBC Statement & PreparedStatement (Lectures 37-42)
 * 2. CRUD operations (INSERT, SELECT, UPDATE) with ResultSet mapping
 * 3. Type-safe Generics and try-with-resources (Lectures 47-48).
 */
public class BookingDAO {

    private final HashMap<String, Booking> inMemoryBookingMap = new HashMap<>();
    private String lastError = null;

    public synchronized String getLastError() {
        return lastError;
    }

    public synchronized boolean saveBooking(Booking booking) {
        if (booking == null) {
            return false;
        }
        lastError = null;

        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) {
            inMemoryBookingMap.put(booking.getBookingId(), booking);
            return true;
        }

        String sql = "INSERT INTO bookings (booking_id, pnr, user_id, train_number, booking_date, total_fare, payment_status, txn_ref) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, booking.getBookingId());
            pstmt.setString(2, booking.getPnr());
            pstmt.setString(3, booking.getUserId());
            pstmt.setString(4, booking.getTrainNumber());
            pstmt.setString(5, booking.getBookingDate());
            pstmt.setDouble(6, booking.getTotalFare());
            pstmt.setString(7, booking.getPaymentStatus());
            pstmt.setString(8, booking.getTransactionReference());

            int count = pstmt.executeUpdate();
            if (count > 0) {
                inMemoryBookingMap.put(booking.getBookingId(), booking);
                return true;
            }
            return false;
        } catch (SQLException sqle) {
            lastError = sqle.getMessage();
            System.out.println(">> [JDBC BookingDAO Error] " + sqle.getMessage());
            return false;
        }
    }

    public synchronized Booking findBookingById(String bookingId) {
        if (bookingId == null) {
            return null;
        }
        lastError = null;

        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) {
            return inMemoryBookingMap.get(bookingId);
        }

        String sql = "SELECT booking_id, pnr, user_id, train_number, booking_date, total_fare, payment_status, txn_ref FROM bookings WHERE booking_id = ?";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, bookingId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    Booking loaded = mapRowToBooking(rs);
                    inMemoryBookingMap.put(loaded.getBookingId(), loaded);
                    return loaded;
                }
            }
            return null;
        } catch (SQLException sqle) {
            lastError = sqle.getMessage();
            System.out.println(">> [JDBC BookingDAO Error] " + sqle.getMessage());
        }

        return inMemoryBookingMap.get(bookingId);
    }

    public synchronized List<Booking> findBookingsByUserId(String userId) {
        ArrayList<Booking> results = new ArrayList<>();
        if (userId == null) {
            return results;
        }
        lastError = null;

        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) {
            Iterator<Booking> it = inMemoryBookingMap.values().iterator();
            while (it.hasNext()) {
                Booking b = it.next();
                if (userId.equalsIgnoreCase(b.getUserId())) {
                    results.add(b);
                }
            }
            return results;
        }

        String sql = "SELECT booking_id, pnr, user_id, train_number, booking_date, total_fare, payment_status, txn_ref "
                + "FROM bookings WHERE LOWER(user_id) = LOWER(?) ORDER BY booking_date DESC, booking_id DESC";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, userId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    Booking b = mapRowToBooking(rs);
                    inMemoryBookingMap.put(b.getBookingId(), b);
                    results.add(b);
                }
            }
            return results;
        } catch (SQLException sqle) {
            lastError = sqle.getMessage();
            System.out.println(">> [JDBC BookingDAO Error] " + sqle.getMessage());
        }

        return results;
    }

    /**
     * Updates payment status by PNR (e.g., REFUNDED on cancellation).
     */
    public synchronized boolean updatePaymentStatusByPnr(String pnr, String paymentStatus) {
        if (pnr == null || paymentStatus == null) {
            return false;
        }
        lastError = null;
        boolean updatedInMemory = false;
        for (Booking b : inMemoryBookingMap.values()) {
            if (pnr.equalsIgnoreCase(b.getPnr())) {
                b.setPaymentStatus(paymentStatus);
                updatedInMemory = true;
            }
        }

        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) {
            return updatedInMemory;
        }

        String sql = "UPDATE bookings SET payment_status = ? WHERE pnr = ?";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, paymentStatus);
            pstmt.setString(2, pnr);
            return pstmt.executeUpdate() > 0 || updatedInMemory;
        } catch (SQLException sqle) {
            lastError = sqle.getMessage();
            System.out.println(">> [JDBC BookingDAO Error] " + sqle.getMessage());
            return updatedInMemory;
        }
    }

    /**
     * Retrieves all bookings from the database `bookings` table using JDBC Statement (Lectures 37-39)
     * when connected, falling back to the in-memory store only when offline.
     */
    public synchronized List<Booking> findAllBookings() {
        lastError = null;
        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) {
            lastError = DatabaseConnection.getLastConnectionError();
            return new ArrayList<>(inMemoryBookingMap.values());
        }

        ArrayList<Booking> results = new ArrayList<>();
        String sql = "SELECT booking_id, pnr, user_id, train_number, booking_date, total_fare, payment_status, txn_ref "
                + "FROM bookings ORDER BY booking_date DESC, booking_id DESC";
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                Booking b = mapRowToBooking(rs);
                inMemoryBookingMap.put(b.getBookingId(), b);
                results.add(b);
            }
            return results;
        } catch (SQLException sqle) {
            lastError = sqle.getMessage();
            System.out.println(">> [JDBC BookingDAO Error] " + sqle.getMessage());
            return results;
        }
    }

    private Booking mapRowToBooking(ResultSet rs) throws SQLException {
        return new Booking(
                rs.getString("booking_id"),
                rs.getString("pnr"),
                rs.getString("user_id"),
                rs.getString("train_number"),
                rs.getString("booking_date"),
                rs.getDouble("total_fare"),
                rs.getString("payment_status"),
                rs.getString("txn_ref")
        );
    }
}
