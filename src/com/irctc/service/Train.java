package com.irctc.service;

import com.irctc.model.Route;
import com.irctc.model.SeatInventory;
import com.irctc.model.TrainSchedule;

/**
 * Train represents a scheduled train service with routes, schedules, and seat inventory.
 * Demonstrates:
 * 1. Object-Oriented Composition (Lectures 1-5)
 * 2. Generic Comparable<Train> interface (Lectures 23-25, 47-48)
 * 3. Encapsulation and business logic.
 */
public class Train implements Comparable<Train> {

    private String trainNumber;
    private String trainName;
    private Route route;
    private TrainSchedule schedule;
    private SeatInventory seatInventory;
    private double baseFare;
    private double tatkalFare;

    public Train(String trainNumber, String trainName, Route route, TrainSchedule schedule,
                 int totalCoaches, int seatsPerCoach, int tatkalSeatPercentage, double baseFare) {
        this.trainNumber = trainNumber;
        this.trainName = trainName;
        this.route = route;
        this.schedule = schedule;
        this.seatInventory = new SeatInventory(totalCoaches, seatsPerCoach, tatkalSeatPercentage);
        this.baseFare = baseFare;
        this.tatkalFare = baseFare * 1.30;
    }

    public String getTrainNumber() {
        return trainNumber;
    }

    public void setTrainNumber(String trainNumber) {
        this.trainNumber = trainNumber;
    }

    public String getTrainName() {
        return trainName;
    }

    public void setTrainName(String trainName) {
        this.trainName = trainName;
    }

    public Route getRoute() {
        return route;
    }

    public void setRoute(Route route) {
        this.route = route;
    }

    public TrainSchedule getSchedule() {
        return schedule;
    }

    public void setSchedule(TrainSchedule schedule) {
        this.schedule = schedule;
    }

    public SeatInventory getSeatInventory() {
        return seatInventory;
    }

    public double getBaseFare() {
        return baseFare;
    }

    public void setBaseFare(double baseFare) {
        this.baseFare = baseFare;
        this.tatkalFare = baseFare * 1.30;
    }

    public double getTatkalFare() {
        return tatkalFare;
    }

    public int getAvailableGeneralSeats() {
        return seatInventory.getAvailableGeneralSeats();
    }

    public int getAvailableTatkalSeats() {
        return seatInventory.getAvailableTatkalSeats();
    }

    public int getTotalAvailableSeats() {
        return seatInventory.getTotalAvailableSeats();
    }

    /**
     * Comparable<Train> implementation comparing trains by trainNumber.
     */
    @Override
    public int compareTo(Train other) {
        if (other == null) {
            return 0;
        }
        return this.trainNumber.compareTo(other.trainNumber);
    }

    @Override
    public String toString() {
        return String.format("%-6s | %-24s | %-22s | Dep: %-5s | Arr: %-5s | Fare: Rs. %-6.2f | Avail: Gen(%d), Tatkal(%d)",
                trainNumber, trainName,
                (route.getSourceStation() + " -> " + route.getDestinationStation()),
                schedule.getDepartureTime(), schedule.getArrivalTime(),
                baseFare, getAvailableGeneralSeats(), getAvailableTatkalSeats());
    }
}
