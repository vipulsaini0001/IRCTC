package com.irctc.model;

import java.util.List;
import java.util.ArrayList;

/**
 * BookingRequest encapsulates the parameters needed to process a reservation request.
 * Demonstrates request decoupling in producer-consumer multithreading (Lectures 26-33).
 */
public class BookingRequest {

    private String requestId;
    private String trainNumber;
    private User user;
    private List<Passenger> passengerList;
    private boolean isTatkal;
    private String journeyDate;
    private String idProofType;
    private String idProofNumber;
    private long requestTimestamp;

    public BookingRequest() {
        this.passengerList = new ArrayList<>();
        this.requestTimestamp = System.currentTimeMillis();
    }

    public BookingRequest(String requestId, String trainNumber, User user, List<Passenger> passengerList,
                          boolean isTatkal, String journeyDate, String idProofType, String idProofNumber) {
        this.requestId = requestId;
        this.trainNumber = trainNumber;
        this.user = user;
        this.passengerList = (passengerList != null) ? passengerList : new ArrayList<>();
        this.isTatkal = isTatkal;
        this.journeyDate = journeyDate;
        this.idProofType = idProofType;
        this.idProofNumber = idProofNumber;
        this.requestTimestamp = System.currentTimeMillis();
    }

    public String getRequestId() {
        return requestId;
    }

    public void setRequestId(String requestId) {
        this.requestId = requestId;
    }

    public String getTrainNumber() {
        return trainNumber;
    }

    public void setTrainNumber(String trainNumber) {
        this.trainNumber = trainNumber;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public List<Passenger> getPassengerList() {
        return passengerList;
    }

    public void setPassengerList(List<Passenger> passengerList) {
        this.passengerList = passengerList;
    }

    public boolean isTatkal() {
        return isTatkal;
    }

    public void setTatkal(boolean tatkal) {
        isTatkal = tatkal;
    }

    public String getJourneyDate() {
        return journeyDate;
    }

    public void setJourneyDate(String journeyDate) {
        this.journeyDate = journeyDate;
    }

    public String getIdProofType() {
        return idProofType;
    }

    public void setIdProofType(String idProofType) {
        this.idProofType = idProofType;
    }

    public String getIdProofNumber() {
        return idProofNumber;
    }

    public void setIdProofNumber(String idProofNumber) {
        this.idProofNumber = idProofNumber;
    }

    public long getRequestTimestamp() {
        return requestTimestamp;
    }

    public void setRequestTimestamp(long requestTimestamp) {
        this.requestTimestamp = requestTimestamp;
    }

    @Override
    public String toString() {
        return "BookingRequest [ID=" + requestId + ", Train=" + trainNumber + ", User="
                + (user != null ? user.getUsername() : "ANONYMOUS")
                + ", Passengers=" + passengerList.size() + ", Tatkal=" + isTatkal + "]";
    }
}
