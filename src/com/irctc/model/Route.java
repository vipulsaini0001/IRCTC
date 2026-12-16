package com.irctc.model;

import java.util.Set;
import java.util.HashSet;
import java.util.LinkedHashSet;

/**
 * Route model representing the travel path from source to destination.
 * Demonstrates:
 * 1. 1D Arrays and String manipulation (Lectures 6-9)
 * 2. HashSet for fast O(1) station membership lookups (Lectures 16-19)
 * 3. LinkedHashSet to maintain ordered, unique itinerary of stations (Lectures 16-19)
 */
public class Route {

    private String sourceStation;
    private String destinationStation;
    private double distanceInKm;
    private String[] intermediateStations; // 1D array of intermediate stations

    // HashSet: O(1) station lookup (Lecture 16-19, 47-48)
    private HashSet<String> stationCodeSet;

    // LinkedHashSet: Preserves unique, insertion-ordered station halts (Lecture 16-19, 47-48)
    private LinkedHashSet<String> orderedStations;

    public Route() {
        this.intermediateStations = new String[0];
        this.stationCodeSet = new HashSet<>();
        this.orderedStations = new LinkedHashSet<>();
    }

    public Route(String sourceStation, String destinationStation, double distanceInKm, String[] intermediateStations) {
        this.sourceStation = sourceStation;
        this.destinationStation = destinationStation;
        this.distanceInKm = distanceInKm;
        this.stationCodeSet = new HashSet<>();
        this.orderedStations = new LinkedHashSet<>();

        if (intermediateStations != null) {
            this.intermediateStations = new String[intermediateStations.length];
            System.arraycopy(intermediateStations, 0, this.intermediateStations, 0, intermediateStations.length);
        } else {
            this.intermediateStations = new String[0];
        }

        rebuildStationCollections();
    }

    /**
     * Rebuilds HashSet and LinkedHashSet collections based on route endpoints and intermediate halts.
     * Demonstrates HashSet and LinkedHashSet mechanics (Lectures 16-19).
     */
    private void rebuildStationCollections() {
        stationCodeSet.clear();
        orderedStations.clear();

        if (sourceStation != null) {
            String src = sourceStation.trim().toUpperCase();
            stationCodeSet.add(src);
            orderedStations.add(src);
        }

        if (intermediateStations != null) {
            for (int i = 0; i < intermediateStations.length; i++) {
                if (intermediateStations[i] != null) {
                    String stop = intermediateStations[i].trim().toUpperCase();
                    stationCodeSet.add(stop);
                    orderedStations.add(stop);
                }
            }
        }

        if (destinationStation != null) {
            String dest = destinationStation.trim().toUpperCase();
            stationCodeSet.add(dest);
            orderedStations.add(dest);
        }
    }

    public String getSourceStation() {
        return sourceStation;
    }

    public void setSourceStation(String sourceStation) {
        this.sourceStation = sourceStation;
        rebuildStationCollections();
    }

    public String getDestinationStation() {
        return destinationStation;
    }

    public void setDestinationStation(String destinationStation) {
        this.destinationStation = destinationStation;
        rebuildStationCollections();
    }

    public double getDistanceInKm() {
        return distanceInKm;
    }

    public void setDistanceInKm(double distanceInKm) {
        this.distanceInKm = distanceInKm;
    }

    public String[] getIntermediateStations() {
        return intermediateStations;
    }

    public void setIntermediateStations(String[] intermediateStations) {
        if (intermediateStations != null) {
            this.intermediateStations = new String[intermediateStations.length];
            System.arraycopy(intermediateStations, 0, this.intermediateStations, 0, intermediateStations.length);
        } else {
            this.intermediateStations = new String[0];
        }
        rebuildStationCollections();
    }

    public Set<String> getStationCodeSet() {
        return stationCodeSet;
    }

    public LinkedHashSet<String> getOrderedStations() {
        return orderedStations;
    }

    /**
     * Checks if a station is part of this route using O(1) HashSet lookup.
     * Demonstrates HashSet lookup efficiency (Lectures 16-19).
     */
    public boolean containsStation(String stationNameOrCode) {
        if (stationNameOrCode == null) {
            return false;
        }
        return stationCodeSet.contains(stationNameOrCode.trim().toUpperCase());
    }

    /**
     * Checks if this route matches the given source and destination query.
     */
    public boolean matches(String querySource, String queryDestination) {
        if (querySource == null || queryDestination == null) {
            return false;
        }
        boolean srcMatches = sourceStation.equalsIgnoreCase(querySource.trim());
        boolean destMatches = destinationStation.equalsIgnoreCase(queryDestination.trim());
        return srcMatches && destMatches;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append(sourceStation).append(" -> ");
        for (int i = 0; i < intermediateStations.length; i++) {
            sb.append(intermediateStations[i]).append(" -> ");
        }
        sb.append(destinationStation).append(" (").append(distanceInKm).append(" km)");
        return sb.toString();
    }
}
