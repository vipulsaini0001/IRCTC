package com.irctc.model;

/**
 * TrainSchedule encapsulates departure time, arrival time, and duration.
 * Demonstrates basic encapsulation and String formatting (Lectures 1-9).
 */
public class TrainSchedule {

    private String departureTime; // Format "HH:mm"
    private String arrivalTime;   // Format "HH:mm"
    private double durationHours;
    private String operatingDays; // e.g. "DAILY", "MON, WED, FRI"

    public TrainSchedule() {
        this.operatingDays = "DAILY";
    }

    public TrainSchedule(String departureTime, String arrivalTime, double durationHours, String operatingDays) {
        this.departureTime = departureTime;
        this.arrivalTime = arrivalTime;
        this.durationHours = durationHours;
        this.operatingDays = operatingDays;
    }

    public String getDepartureTime() {
        return departureTime;
    }

    public void setDepartureTime(String departureTime) {
        this.departureTime = departureTime;
    }

    public String getArrivalTime() {
        return arrivalTime;
    }

    public void setArrivalTime(String arrivalTime) {
        this.arrivalTime = arrivalTime;
    }

    public double getDurationHours() {
        return durationHours;
    }

    public void setDurationHours(double durationHours) {
        this.durationHours = durationHours;
    }

    public String getOperatingDays() {
        return operatingDays;
    }

    public void setOperatingDays(String operatingDays) {
        this.operatingDays = operatingDays;
    }

    @Override
    public String toString() {
        return "Dep: " + departureTime + " | Arr: " + arrivalTime + " | Duration: " + durationHours + " hrs | Days: " + operatingDays;
    }
}
