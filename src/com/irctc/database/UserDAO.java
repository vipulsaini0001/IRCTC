package com.irctc.database;

import java.util.Set;
import com.irctc.model.Admin;
import com.irctc.model.User;
import com.irctc.utility.PasswordHasher;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.HashSet;

/**
 * Data Access Object for User entity.
 * Demonstrates:
 * 1. JDBC PreparedStatements and SQL Queries (Lectures 34-42)
 * 2. ResultSet processing and try-with-resources (Lectures 37-42)
 * 3. HashSet<String> for unique registered username tracking (Lectures 16-19, 47-48)
 * 4. SQL DELETE via deleteUser() (Lectures 40-42)
 * 5. Graceful in-memory fallback for offline environments.
 * 6. Passwords are stored only as salted PBKDF2WithHmacSHA256 hashes (see PasswordHasher).
 */
public class UserDAO {

    // In-memory fallback map (username -> User)
    private final HashMap<String, User> inMemoryUserMap = new HashMap<>();

    // HashSet ensuring unique registered usernames (Lectures 16-19)
    private final HashSet<String> registeredUsernames = new HashSet<>();

    public synchronized boolean isUsernameTaken(String username) {
        if (username == null) {
            return false;
        }
        String key = username.trim().toLowerCase();
        if (registeredUsernames.contains(key)) {
            return true;
        }
        if (DatabaseConnection.isConnected() && findUserByUsername(username.trim()) != null) {
            registeredUsernames.add(key);
            return true;
        }
        return false;
    }

    public synchronized boolean saveUser(User user) {
        if (user == null || user.getUsername() == null) {
            return false;
        }

        String unameKey = user.getUsername().trim().toLowerCase();
        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) {
            registeredUsernames.add(unameKey);
            inMemoryUserMap.put(user.getUsername(), user);
            return true; // Saved to in-memory store
        }

        String sql = "INSERT INTO users (username, password, full_name, email, phone, role) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, user.getUsername());
            pstmt.setString(2, user.getPasswordHash()); // salted PBKDF2 hash, never plain text
            pstmt.setString(3, user.getFullName());
            pstmt.setString(4, user.getEmail());
            pstmt.setString(5, user.getPhone());
            pstmt.setString(6, user.getRole());

            int rowsAffected = pstmt.executeUpdate();
            if (rowsAffected > 0) {
                registeredUsernames.add(unameKey);
                inMemoryUserMap.put(user.getUsername(), user);
                return true;
            }
            return false;
        } catch (SQLException sqle) {
            System.out.println(">> [JDBC UserDAO Error] " + sqle.getMessage());
            return false;
        }
    }

    public synchronized User findUserByUsername(String username) {
        if (username == null) {
            return null;
        }

        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) {
            return inMemoryUserMap.get(username);
        }

        String sql = "SELECT username, password, full_name, email, phone, role FROM users WHERE username = ?";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, username);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    String uname = rs.getString("username");
                    String storedPassword = rs.getString("password");
                    String fullName = rs.getString("full_name");
                    String email = rs.getString("email");
                    String phone = rs.getString("phone");
                    String role = rs.getString("role");

                    User loadedUser = "ADMIN".equalsIgnoreCase(role)
                            ? new Admin(uname, null, fullName, email, phone, "ADMIN-DB", "Railway Operations")
                            : new User(uname, null, fullName, email, phone, role);
                    if (PasswordHasher.isHashed(storedPassword)) {
                        loadedUser.setPasswordHash(storedPassword);
                    } else if (storedPassword != null) {
                        // Legacy row from before hashing was added: hash it now and upgrade the row.
                        loadedUser.setPassword(storedPassword);
                        upgradeLegacyPassword(conn, uname, loadedUser.getPasswordHash());
                    }
                    inMemoryUserMap.put(uname, loadedUser);
                    registeredUsernames.add(uname.trim().toLowerCase());
                    return loadedUser;
                }
            }
        } catch (SQLException sqle) {
            System.out.println(">> [JDBC UserDAO Warning] " + sqle.getMessage());
        }

        return inMemoryUserMap.get(username);
    }

    /** One-time migration of a legacy plain-text password column value to a salted hash. */
    private void upgradeLegacyPassword(Connection conn, String username, String hash) {
        try (PreparedStatement upd = conn.prepareStatement("UPDATE users SET password = ? WHERE username = ?")) {
            upd.setString(1, hash);
            upd.setString(2, username);
            upd.executeUpdate();
        } catch (SQLException sqle) {
            System.out.println(">> [JDBC UserDAO Warning] Could not upgrade legacy password row: " + sqle.getMessage());
        }
    }

    /**
     * SQL DELETE using PreparedStatement (Lectures 40-42). Removes the user from the
     * in-memory store (and the unique-username set) and from the database when connected.
     */
    public synchronized boolean deleteUser(String username) {
        if (username == null) {
            return false;
        }
        boolean removed = inMemoryUserMap.remove(username) != null;
        registeredUsernames.remove(username.trim().toLowerCase());

        Connection conn = DatabaseConnection.getConnection();
        if (conn == null) {
            return removed;
        }

        try (PreparedStatement pstmt = conn.prepareStatement("DELETE FROM users WHERE username = ?")) {
            pstmt.setString(1, username);
            return pstmt.executeUpdate() > 0 || removed;
        } catch (SQLException sqle) {
            System.out.println(">> [JDBC UserDAO Warning] " + sqle.getMessage());
            return removed;
        }
    }

    public synchronized boolean authenticate(String username, String password) {
        User user = findUserByUsername(username);
        if (user != null) {
            return user.verifyPassword(password);
        }
        return false;
    }

    public synchronized Set<String> getRegisteredUsernames() {
        return registeredUsernames;
    }
}
