package com.irctc.database;

import java.util.List;
import com.irctc.model.GeneralTicket;
import com.irctc.model.Passenger;
import com.irctc.model.TatkalTicket;
import com.irctc.model.Ticket;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;

/**
 * Data Access Object for Ticket records.
 * Demonstrates:
 * 1. JDBC INSERT, SELECT and UPDATE statements (Lectures 37-42)
 * 2. PreparedStatement parameter binding and try-with-resources
 * 3. Hydration of Ticket + Passenger entities from relational tables.
 */
public class TicketDAO {

    private final HashMap<String, Ticket> inMemoryTicketMap = new HashMap<>();
    private final PassengerDAO passengerDAO;

    public TicketDAO() {
        this.passengerDAO = new PassengerDAO();
    }

    public TicketDAO(PassengerDAO passengerDAO) {
        this.passengerDAO = (passengerDAO != null) ? passengerDAO : new PassengerDAO();
    }

    public synchronized boolean saveTicket(Ticket ticket) {
        if (ticket == null) {
            return false;
        }

        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) {
            inMemoryTicketMap.put(ticket.getPnr(), ticket);
            return true;
        }

        String sql = "INSERT INTO tickets (pnr, train_number, journey_date, total_fare, booking_status, ticket_type, created_timestamp) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, ticket.getPnr());
            pstmt.setString(2, ticket.getTrainNumber());
            pstmt.setString(3, ticket.getJourneyDate());
            pstmt.setDouble(4, ticket.getTotalFare());
            pstmt.setString(5, ticket.getBookingStatus());
            pstmt.setString(6, ticket.getTicketType());
            pstmt.setLong(7, ticket.getBookingTimestamp());

            int count = pstmt.executeUpdate();
            if (count > 0) {
                inMemoryTicketMap.put(ticket.getPnr(), ticket);
                return true;
            }
            return false;
        } catch (SQLException sqle) {
            System.out.println(">> [JDBC TicketDAO Error] " + sqle.getMessage());
            return false;
        }
    }

    public synchronized Ticket findTicketByPnr(String pnr) {
        if (pnr == null) {
            return null;
        }

        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) {
            return inMemoryTicketMap.get(pnr);
        }

        String sql = "SELECT pnr, train_number, journey_date, total_fare, booking_status, ticket_type, created_timestamp FROM tickets WHERE pnr = ?";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, pnr);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    Ticket loaded = mapRowToTicket(rs);
                    inMemoryTicketMap.put(loaded.getPnr(), loaded);
                    return loaded;
                }
            }
        } catch (SQLException sqle) {
            System.out.println(">> [JDBC TicketDAO Warning] " + sqle.getMessage());
        }

        return inMemoryTicketMap.get(pnr);
    }

    public synchronized List<Ticket> loadAllTickets() {
        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) {
            return new ArrayList<>(inMemoryTicketMap.values());
        }

        ArrayList<Ticket> list = new ArrayList<>();
        String sql = "SELECT pnr, train_number, journey_date, total_fare, booking_status, ticket_type, created_timestamp FROM tickets ORDER BY created_timestamp";
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                Ticket t = mapRowToTicket(rs);
                inMemoryTicketMap.put(t.getPnr(), t);
                list.add(t);
            }
            return list;
        } catch (SQLException sqle) {
            System.out.println(">> [JDBC TicketDAO Warning] " + sqle.getMessage());
        }
        return new ArrayList<>(inMemoryTicketMap.values());
    }

    public synchronized boolean updateTicketStatus(String pnr, String newStatus) {
        if (pnr == null || newStatus == null) {
            return false;
        }

        Ticket ticket = inMemoryTicketMap.get(pnr);
        if (ticket != null) {
            ticket.setBookingStatus(newStatus);
        }

        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) {
            return ticket != null;
        }

        String sql = "UPDATE tickets SET booking_status = ? WHERE pnr = ?";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, newStatus);
            pstmt.setString(2, pnr);
            int count = pstmt.executeUpdate();
            return count > 0 || ticket != null;
        } catch (SQLException sqle) {
            System.out.println(">> [JDBC TicketDAO Error] " + sqle.getMessage());
            return false;
        }
    }

    private Ticket mapRowToTicket(ResultSet rs) throws SQLException {
        String p = rs.getString("pnr");
        String trainNum = rs.getString("train_number");
        String jDate = rs.getString("journey_date");
        double fare = rs.getDouble("total_fare");
        String status = rs.getString("booking_status");
        String type = rs.getString("ticket_type");
        long createdTs = rs.getLong("created_timestamp");

        List<Passenger> passengers = passengerDAO.findPassengersByPnr(p);
        Ticket ticket;
        if (type != null && type.contains("TATKAL")) {
            ticket = new TatkalTicket(p, trainNum, jDate, passengers, fare, status, fare * 0.3, "AADHAAR", "ON-FILE");
        } else {
            ticket = new GeneralTicket(p, trainNum, jDate, passengers, fare, status, "GENERAL");
        }
        if (createdTs > 0) {
            ticket.setBookingTimestamp(createdTs);
        }
        return ticket;
    }
}
