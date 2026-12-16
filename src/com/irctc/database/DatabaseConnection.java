package com.irctc.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Manages JDBC Database Connectivity and runtime status.
 * Demonstrates:
 * 1. JDBC Architecture and DriverManager (Lectures 34-36)
 * 2. JDBC URL and Connection handling (Lectures 34-36)
 * 3. Clear separation of live database verification vs in-memory fallback mode.
 */
public class DatabaseConnection {

    // Default non-secret JDBC settings; override via environment variables (Lectures 34-42)
    public static final String DEFAULT_DRIVER = "com.mysql.cj.jdbc.Driver";
    public static final String POSTGRES_DRIVER = "org.postgresql.Driver";
    public static final String DEFAULT_URL = "jdbc:mysql://localhost:3306/irctc_db?useSSL=false&allowPublicKeyRetrieval=true";
    public static final String DEFAULT_USER = "root";

    public static final String ENV_DB_URL = "IRCTC_DB_URL";
    public static final String ENV_DB_USER = "IRCTC_DB_USER";
    public static final String ENV_DB_PASSWORD = "IRCTC_DB_PASSWORD";

    private static Connection connection = null;
    private static boolean isDriverAvailable = false;
    private static boolean isDatabaseConnected = false;
    private static String lastConnectionError = null;

    static {
        String configuredUrl = getJdbcUrl();
        String driverToLoad = configuredUrl.startsWith("jdbc:postgresql:") ? POSTGRES_DRIVER : DEFAULT_DRIVER;
        try {
            // Attempt to load driver class without failing system startup
            Class.forName(driverToLoad);
            isDriverAvailable = true;
        } catch (ClassNotFoundException cnfe) {
            isDriverAvailable = false;
            lastConnectionError = "JDBC Driver class not found on classpath: " + driverToLoad;
        }
    }

    public static String getJdbcUrl() {
        String envUrl = System.getenv(ENV_DB_URL);
        if (envUrl != null && !envUrl.trim().isEmpty()) {
            return envUrl.trim();
        }
        String propUrl = System.getProperty("irctc.db.url");
        return (propUrl != null && !propUrl.trim().isEmpty()) ? propUrl.trim() : DEFAULT_URL;
    }

    public static String getJdbcUser() {
        String envUser = System.getenv(ENV_DB_USER);
        if (envUser != null && !envUser.trim().isEmpty()) {
            return envUser.trim();
        }
        String propUser = System.getProperty("irctc.db.user");
        return (propUser != null && !propUser.trim().isEmpty()) ? propUser.trim() : DEFAULT_USER;
    }

    public static String getJdbcPassword() {
        String envPassword = System.getenv(ENV_DB_PASSWORD);
        if (envPassword != null) {
            return envPassword;
        }
        return System.getProperty("irctc.db.password");
    }

    public static boolean isPasswordConfigured() {
        return getJdbcPassword() != null;
    }

    public static String getLastConnectionError() {
        return lastConnectionError;
    }

    /**
     * Attempts to establish a JDBC connection or records the connection error cleanly.
     */
    public static Connection getConnection() {
        if (!isDriverAvailable) {
            return null;
        }

        String password = getJdbcPassword();
        if (password == null) {
            isDatabaseConnected = false;
            connection = null;
            lastConnectionError = ENV_DB_PASSWORD + " environment variable is not set.";
            return null;
        }

        try {
            if (connection == null || connection.isClosed() || !connection.isValid(2)) {
                connection = DriverManager.getConnection(getJdbcUrl(), getJdbcUser(), password);
                isDatabaseConnected = true;
                lastConnectionError = null;
            }
        } catch (SQLException sqle) {
            isDatabaseConnected = false;
            connection = null;
            lastConnectionError = sqle.getMessage();
        }
        return connection;
    }

    /**
     * Attempts to obtain (or re-establish) the shared connection and reports whether it is usable.
     * The connection is a shared singleton owned by this class, so callers must NOT close it.
     */
    public static boolean tryConnect() {
        return getConnection() != null;
    }

    public static boolean isDriverAvailable() {
        return isDriverAvailable;
    }

    public static boolean isConnected() {
        if (connection != null) {
            try {
                isDatabaseConnected = !connection.isClosed() && connection.isValid(2);
                return isDatabaseConnected;
            } catch (SQLException e) {
                isDatabaseConnected = false;
                lastConnectionError = e.getMessage();
                return false;
            }
        }
        return isDatabaseConnected;
    }

    /**
     * Explicit verification of live JDBC database connection.
     * Returns true ONLY if driver exists, IRCTC_DB_PASSWORD is set, AND actual connection succeeds.
     * Does not falsify results or assume success if offline.
     */
    public static boolean verifyLiveConnection() {
        if (!isDriverAvailable) {
            return false;
        }
        String password = getJdbcPassword();
        if (password == null) {
            lastConnectionError = ENV_DB_PASSWORD + " environment variable is not set.";
            return false;
        }
        try (Connection testConn = DriverManager.getConnection(getJdbcUrl(), getJdbcUser(), password)) {
            boolean connected = (testConn != null && !testConn.isClosed());
            if (connected) {
                lastConnectionError = null;
            }
            return connected;
        } catch (SQLException sqle) {
            lastConnectionError = sqle.getMessage();
            return false;
        }
    }

    public static void closeConnection() {
        if (connection != null) {
            try {
                connection.close();
                connection = null;
                isDatabaseConnected = false;
                System.out.println(">> [JDBC] Database connection closed successfully.");
            } catch (SQLException e) {
                System.out.println(">> [JDBC] Error closing database connection: " + e.getMessage());
            }
        }
    }

    /**
     * Prints a clear one-line startup banner showing live MySQL vs offline fallback mode.
     */
    public static void printStartupStatus() {
        if (!isConnected() && isDriverAvailable) {
            tryConnect();
        }
        if (isConnected()) {
            System.out.println(">> [DATABASE STATUS] CONNECTED to live database: " + getJdbcUrl());
        } else {
            String reason = !isDriverAvailable
                    ? "JDBC driver JAR not on classpath"
                    : (lastConnectionError != null ? lastConnectionError : "Database server unreachable");
            System.out.println(">> [DATABASE STATUS] Running in OFFLINE / IN-MEMORY DEMO MODE (" + reason + ")");
        }
    }
}
