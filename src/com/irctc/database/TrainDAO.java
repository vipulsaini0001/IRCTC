package com.irctc.database;

import java.util.List;
import com.irctc.model.Route;
import com.irctc.model.TrainSchedule;
import com.irctc.service.Train;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;

/**
 * Data Access Object for Train records.
 * Demonstrates:
 * 1. JDBC Statement (static queries) & PreparedStatement (parameter binding) (Lectures 37-39)
 * 2. Full CRUD operations and ResultSet mapping (Lectures 40-42)
 * 3. Graceful fallback mode for environments without a database server.
 */
public class TrainDAO {

    private final HashMap<String, Train> inMemoryTrainMap = new HashMap<>();

    public synchronized boolean saveTrain(Train train) {
        if (train == null) {
            return false;
        }

        inMemoryTrainMap.put(train.getTrainNumber(), train);

        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) {
            return true;
        }

        String sql = "INSERT INTO trains (train_number, train_name, source_station, dest_station, departure_time, arrival_time, base_fare) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, train.getTrainNumber());
            pstmt.setString(2, train.getTrainName());
            pstmt.setString(3, train.getRoute() != null ? train.getRoute().getSourceStation() : "NDLS");
            pstmt.setString(4, train.getRoute() != null ? train.getRoute().getDestinationStation() : "BCT");
            pstmt.setString(5, train.getSchedule() != null ? train.getSchedule().getDepartureTime() : "06:00");
            pstmt.setString(6, train.getSchedule() != null ? train.getSchedule().getArrivalTime() : "14:00");
            pstmt.setDouble(7, train.getBaseFare());

            int affected = pstmt.executeUpdate();
            return affected > 0;
        } catch (SQLException sqle) {
            System.out.println(">> [JDBC TrainDAO Error] " + sqle.getMessage());
            return false;
        }
    }

    public synchronized Train findTrainByNumber(String trainNumber) {
        if (trainNumber == null) {
            return null;
        }

        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) {
            return inMemoryTrainMap.get(trainNumber);
        }

        String sql = "SELECT train_number, train_name, source_station, dest_station, departure_time, arrival_time, base_fare FROM trains WHERE train_number = ?";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, trainNumber);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return mapRowToTrain(rs);
                }
            }
        } catch (SQLException sqle) {
            System.out.println(">> [JDBC TrainDAO Warning] " + sqle.getMessage());
        }

        return inMemoryTrainMap.get(trainNumber);
    }

    /**
     * Updates a train's base fare in memory and in the database (UPDATE CRUD, Lectures 40-42).
     */
    public synchronized boolean updateTrainFare(String trainNumber, double newFare) {
        if (trainNumber == null || newFare <= 0) {
            return false;
        }
        Train cached = inMemoryTrainMap.get(trainNumber);
        if (cached != null) {
            cached.setBaseFare(newFare);
        }

        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) {
            return cached != null;
        }

        String sql = "UPDATE trains SET base_fare = ? WHERE train_number = ?";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setDouble(1, newFare);
            pstmt.setString(2, trainNumber);
            return pstmt.executeUpdate() > 0 || cached != null;
        } catch (SQLException sqle) {
            System.out.println(">> [JDBC TrainDAO Warning] " + sqle.getMessage());
            return cached != null;
        }
    }

    /**
     * Deletes a train record by train number (DELETE CRUD, Lectures 40-42).
     */
    public synchronized boolean deleteTrain(String trainNumber) {
        if (trainNumber == null) {
            return false;
        }
        boolean removed = inMemoryTrainMap.remove(trainNumber) != null;

        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) {
            return removed;
        }

        try (PreparedStatement pstmt = conn.prepareStatement("DELETE FROM trains WHERE train_number = ?")) {
            pstmt.setString(1, trainNumber);
            return pstmt.executeUpdate() > 0 || removed;
        } catch (SQLException sqle) {
            System.out.println(">> [JDBC TrainDAO Warning] " + sqle.getMessage());
            return removed;
        }
    }

    /**
     * Loads all trains using JDBC Statement.executeQuery() (Lectures 37-39) when connected,
     * falling back to the in-memory map when offline.
     */
    public synchronized List<Train> loadAllTrains() {
        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) {
            return new ArrayList<>(inMemoryTrainMap.values());
        }

        ArrayList<Train> list = new ArrayList<>();
        String sql = "SELECT train_number, train_name, source_station, dest_station, departure_time, arrival_time, base_fare FROM trains";
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                Train t = mapRowToTrain(rs);
                inMemoryTrainMap.put(t.getTrainNumber(), t);
                list.add(t);
            }
            return list;
        } catch (SQLException sqle) {
            System.out.println(">> [JDBC TrainDAO Warning] " + sqle.getMessage());
        }
        return new ArrayList<>(inMemoryTrainMap.values());
    }

    private Train mapRowToTrain(ResultSet rs) throws SQLException {
        String num = rs.getString("train_number");
        String name = rs.getString("train_name");
        String src = rs.getString("source_station");
        String dest = rs.getString("dest_station");
        String dep = rs.getString("departure_time");
        String arr = rs.getString("arrival_time");
        double fare = rs.getDouble("base_fare");

        Route route = new Route(src, dest, 800.0, new String[0]);
        TrainSchedule sched = new TrainSchedule(dep, arr, 8.0, "DAILY");
        return new Train(num, name, route, sched, 3, 8, 25, fare);
    }
}
