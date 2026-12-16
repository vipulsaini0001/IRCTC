-- ============================================================================
-- IRCTC Tatkal Railway Reservation Simulator - Database Schema
-- Compatible with standard relational databases (MySQL, PostgreSQL, MariaDB)
-- Implements Relational Database and SQL Concepts (Lectures 34-36)
-- ============================================================================


-- ============================================================================
-- RELATIONAL CONCEPTS USED IN THIS SCHEMA (Lectures 34-36)
-- Table   = one entity (users, trains, tickets, passengers, bookings)
-- Row     = one record (e.g. one ticket);  Column = one attribute (e.g. pnr, total_fare)
-- PRIMARY KEY = uniquely identifies a row (users.username, trains.train_number, tickets.pnr ...)
-- FOREIGN KEY = column that points to a primary key in another table
--
-- Relationships:
--   trains (1) ---- (many) tickets       tickets.train_number    -> trains.train_number
--   tickets (1) --- (many) passengers    passengers.pnr          -> tickets.pnr  (ON DELETE CASCADE)
--   tickets (1) --- (many) bookings      bookings.pnr            -> tickets.pnr
--   (bookings.user_id holds the username of the booking user; it is not declared as a
--    foreign key in this simple schema.)
--
-- Java mapping (JDBC with Statement, PreparedStatement, ResultSet & try-with-resources):
--   users -> UserDAO, trains -> TrainDAO, tickets -> TicketDAO,
--   passengers -> PassengerDAO, bookings -> BookingDAO
-- JDBC URL format : jdbc:mysql://<host>:<port>/<database>   (see DatabaseConnection.java)
--                   or jdbc:postgresql://<host>:<port>/<database> (when using PostgreSQL JDBC driver)
-- Optional runtime overrides (no code edit needed):
--   IRCTC_DB_URL, IRCTC_DB_USER, IRCTC_DB_PASSWORD
-- Note: For PostgreSQL, remove MySQL-specific CREATE DATABASE / USE / INSERT IGNORE lines and
--       use ON CONFLICT DO NOTHING (or run the CREATE TABLE statements in a pre-created DB).
-- ============================================================================

CREATE DATABASE IF NOT EXISTS irctc_db;
USE irctc_db;

-- 1. Users Table: Stores registered passengers and system administrators
CREATE TABLE IF NOT EXISTS users (
    username VARCHAR(50) PRIMARY KEY,
    password VARCHAR(255) NOT NULL, -- salted PBKDF2WithHmacSHA256 hash, never plain text
    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(100) NOT NULL UNIQUE,
    phone VARCHAR(15) NOT NULL,
    role VARCHAR(20) DEFAULT 'PASSENGER'
);

-- 2. Trains Table: Stores train schedules, routes, and baseline fare information
CREATE TABLE IF NOT EXISTS trains (
    train_number VARCHAR(10) PRIMARY KEY,
    train_name VARCHAR(100) NOT NULL,
    source_station VARCHAR(10) NOT NULL,
    dest_station VARCHAR(10) NOT NULL,
    departure_time VARCHAR(10) NOT NULL,
    arrival_time VARCHAR(10) NOT NULL,
    base_fare DOUBLE NOT NULL
);

-- 3. Tickets Table: Stores electronic reservation records and quota details
CREATE TABLE IF NOT EXISTS tickets (
    pnr VARCHAR(10) PRIMARY KEY,
    train_number VARCHAR(10) NOT NULL,
    journey_date VARCHAR(20) NOT NULL,
    total_fare DOUBLE NOT NULL,
    booking_status VARCHAR(50) NOT NULL,
    ticket_type VARCHAR(30) NOT NULL,
    created_timestamp BIGINT NOT NULL,
    FOREIGN KEY (train_number) REFERENCES trains(train_number)
);

-- 4. Passengers Table: Stores individual traveler details associated with a PNR
CREATE TABLE IF NOT EXISTS passengers (
    passenger_id VARCHAR(50) PRIMARY KEY,
    pnr VARCHAR(10) NOT NULL,
    name VARCHAR(100) NOT NULL,
    age INT NOT NULL,
    gender VARCHAR(5) NOT NULL,
    berth_preference VARCHAR(20),
    allocated_seat VARCHAR(20) DEFAULT 'NONE',
    booking_status VARCHAR(50) NOT NULL,
    FOREIGN KEY (pnr) REFERENCES tickets(pnr) ON DELETE CASCADE
);

-- 5. Bookings Table: Financial and audit transaction records
CREATE TABLE IF NOT EXISTS bookings (
    booking_id VARCHAR(50) PRIMARY KEY,
    pnr VARCHAR(10) NOT NULL,
    user_id VARCHAR(50) NOT NULL,
    train_number VARCHAR(10) NOT NULL,
    booking_date VARCHAR(20) NOT NULL,
    total_fare DOUBLE NOT NULL,
    payment_status VARCHAR(20) DEFAULT 'SUCCESS',
    txn_ref VARCHAR(100) NOT NULL,
    FOREIGN KEY (pnr) REFERENCES tickets(pnr)
);

-- Default users ('admin' and 'rahul') are NOT inserted here: passwords are stored as salted
-- PBKDF2 hashes that only the Java application can create. Application.seedInitialData()
-- creates both accounts (hashed) on first start-up.
--
-- Upgrading an existing database created before hashing was added:
--   ALTER TABLE users MODIFY password VARCHAR(255) NOT NULL;
-- Old plain-text rows are upgraded to hashes automatically the first time that user is loaded.

-- Seed Sample Trains
INSERT IGNORE INTO trains (train_number, train_name, source_station, dest_station, departure_time, arrival_time, base_fare)
VALUES 
('12952', 'MUMBAI RAJDHANI EXP', 'NDLS', 'MMCT', '16:55', '08:35', 2150.00),
('22436', 'VANDE BHARAT EXPRESS', 'NDLS', 'BSB', '06:00', '14:00', 1750.00),
('12002', 'BHOPAL SHATABDI EXP', 'NDLS', 'BPL', '06:15', '14:40', 1280.00);

-- ============================================================================
-- SAMPLE SQL OPERATIONS (commented out so running this file does not change data).
-- Copy a statement into the MySQL client to try it.
-- ============================================================================
-- SELECT : SELECT train_number, train_name, base_fare FROM trains WHERE source_station = 'NDLS';
-- JOIN   : SELECT t.pnr, p.name, p.allocated_seat
--          FROM tickets t JOIN passengers p ON p.pnr = t.pnr WHERE t.train_number = '12952';
-- INSERT : (users are inserted by UserDAO.saveUser() with a hashed password; do not insert plain text)
-- UPDATE : UPDATE tickets SET booking_status = 'CANCELLED' WHERE pnr = '2412190001';             -- TicketDAO
-- DELETE : DELETE FROM users WHERE username = 'demo';                                             -- UserDAO.deleteUser()
