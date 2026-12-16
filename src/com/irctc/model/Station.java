package com.irctc.model;

/**
 * Station model representing a railway junction or station.
 * Demonstrates Object-Oriented Modeling and Encapsulation (Lectures 1-5).
 */
public class Station {

    private String stationCode;
    private String stationName;
    private int platformCount;

    public Station() {
    }

    public Station(String stationCode, String stationName, int platformCount) {
        if (stationCode == null || stationCode.isBlank() || stationName == null || stationName.isBlank()) {
            throw new IllegalArgumentException("Station code and name must not be blank.");
        }
        if (platformCount <= 0) {
            throw new IllegalArgumentException("Platform count must be positive, got: " + platformCount);
        }
        this.stationCode = stationCode;
        this.stationName = stationName;
        this.platformCount = platformCount;
    }

    public String getStationCode() {
        return stationCode;
    }

    public void setStationCode(String stationCode) {
        this.stationCode = stationCode;
    }

    public String getStationName() {
        return stationName;
    }

    public void setStationName(String stationName) {
        this.stationName = stationName;
    }

    public int getPlatformCount() {
        return platformCount;
    }

    public void setPlatformCount(int platformCount) {
        this.platformCount = platformCount;
    }

    @Override
    public String toString() {
        return stationName + " (" + stationCode + ") [Platforms: " + platformCount + "]";
    }
}
