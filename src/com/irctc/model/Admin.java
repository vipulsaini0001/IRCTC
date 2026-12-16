package com.irctc.model;

/**
 * Admin model representing an administrator with administrative privileges.
 * Demonstrates Inheritance and method overriding (Lectures 1-5).
 */
public class Admin extends User {

    private String employeeId;
    private String department;

    public Admin() {
        super(null, null, null, null, null, "ADMIN");
        this.department = "Railway Operations";
    }

    public Admin(String username, String password, String fullName, String email, String phone, String employeeId, String department) {
        super(username, password, fullName, email, phone, "ADMIN");
        this.employeeId = employeeId;
        this.department = department;
    }

    public String getEmployeeId() {
        return employeeId;
    }

    public void setEmployeeId(String employeeId) {
        this.employeeId = employeeId;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    @Override
    public String toString() {
        return "Admin [" + super.toString() + ", employeeId=" + employeeId + ", department=" + department + "]";
    }
}
