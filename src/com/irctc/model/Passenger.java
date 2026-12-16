package com.irctc.model;

/**
 * Passenger model representing individual travelers on a ticket.
 * Demonstrates Object Modelling, Validation, and String formatting (Lectures 1-9).
 */
public class Passenger {

    private String passengerId;
    private String name;
    private int age;
    private String gender; // "M", "F", "O"
    private String berthPreference; // "LOWER", "MIDDLE", "UPPER", "SIDE_LOWER", "SIDE_UPPER"
    private String allocatedSeatNumber;
    private String bookingStatus; // "CONFIRMED", "TATKAL_CONFIRMED", "WAITING_LIST", "CANCELLED"
    private int waitingListNumber;

    public Passenger() {
        this.bookingStatus = "WAITING_LIST";
        this.allocatedSeatNumber = "NONE";
        this.waitingListNumber = 0;
    }

    public Passenger(String passengerId, String name, int age, String gender, String berthPreference) {
        this.passengerId = passengerId;
        this.name = name;
        this.age = age;
        this.gender = gender;
        this.berthPreference = berthPreference;
        this.bookingStatus = "WAITING_LIST";
        this.allocatedSeatNumber = "NONE";
        this.waitingListNumber = 0;
    }

    public String getPassengerId() {
        return passengerId;
    }

    public void setPassengerId(String passengerId) {
        this.passengerId = passengerId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getAge() {
        return age;
    }

    public void setAge(int age) {
        this.age = age;
    }

    public String getGender() {
        return gender;
    }

    public void setGender(String gender) {
        this.gender = gender;
    }

    public String getBerthPreference() {
        return berthPreference;
    }

    public void setBerthPreference(String berthPreference) {
        this.berthPreference = berthPreference;
    }

    public String getAllocatedSeatNumber() {
        return allocatedSeatNumber;
    }

    public void setAllocatedSeatNumber(String allocatedSeatNumber) {
        this.allocatedSeatNumber = allocatedSeatNumber;
    }

    public String getBookingStatus() {
        return bookingStatus;
    }

    public void setBookingStatus(String bookingStatus) {
        this.bookingStatus = bookingStatus;
    }

    public int getWaitingListNumber() {
        return waitingListNumber;
    }

    public void setWaitingListNumber(int waitingListNumber) {
        this.waitingListNumber = waitingListNumber;
    }

    public boolean isSeniorCitizen() {
        return this.age >= 60;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null || !(obj instanceof Passenger)) {
            return false;
        }
        Passenger other = (Passenger) obj;
        if (this.passengerId != null && other.passengerId != null) {
            return this.passengerId.equals(other.passengerId);
        }
        return false;
    }

    @Override
    public int hashCode() {
        return (passengerId != null) ? passengerId.hashCode() : 0;
    }

    @Override
    public String toString() {
        return String.format("%-10s | %-16s | Age: %-3d | %-2s | Pref: %-10s | Status: %-16s | Seat: %-6s",
                passengerId, name, age, gender, berthPreference,
                ("WAITING_LIST".equals(bookingStatus) && waitingListNumber > 0 ? ("WL-" + waitingListNumber) : bookingStatus),
                allocatedSeatNumber);
    }
}
