package com.irctc.model;

import com.irctc.utility.PasswordHasher;

/**
 * Base User model representing a registered system user.
 * Demonstrates Encapsulation, Constructors, and this keyword (Lectures 1-5).
 */
public class User {

    private String username;
    private String passwordHash; // PBKDF2 salted hash; the plain password is never stored
    private String fullName;
    private String email;
    private String phone;
    private String role; // "PASSENGER" or "ADMIN"

    // Default Constructor
    public User() {
        this.role = "PASSENGER";
    }

    // Parameterized Constructor. 'password' is the PLAIN password supplied at registration;
    // it is hashed immediately (PBKDF2WithHmacSHA256 + random salt) and then discarded.
    public User(String username, String password, String fullName, String email, String phone, String role) {
        this.username = username;
        this.passwordHash = (password == null) ? null : PasswordHasher.hash(password);
        this.fullName = fullName;
        this.email = email;
        this.phone = phone;
        this.role = role;
    }

    // Overloaded Constructor for standard passenger registration
    public User(String username, String password, String fullName, String email, String phone) {
        this(username, password, fullName, email, phone, "PASSENGER");
    }

    // Getters and Setters
    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    /** Returns the stored salted hash (never the plain password). */
    public String getPasswordHash() {
        return passwordHash;
    }

    /** Used when loading an already-hashed value from the database. */
    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    /** Sets a new password from plain text; only its salted hash is kept. */
    public void setPassword(String plainPassword) {
        this.passwordHash = (plainPassword == null) ? null : PasswordHasher.hash(plainPassword);
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    // Authentication helper
    public boolean verifyPassword(String inputPassword) {
        return PasswordHasher.verify(inputPassword, this.passwordHash);
    }

    public boolean isAdmin() {
        return "ADMIN".equalsIgnoreCase(this.role);
    }

    @Override
    public String toString() {
        return "User [username=" + username + ", fullName=" + fullName + ", email=" + email + ", role=" + role + "]";
    }
}
