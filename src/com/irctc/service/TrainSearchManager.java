package com.irctc.service;

import com.irctc.exception.TrainNotFoundException;
import com.irctc.utility.TrainFareComparator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.ListIterator;
import java.util.TreeMap;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * TrainSearchManager manages train inventories and search queries.
 * Demonstrates:
 * 1. HashMap<String, Train> and TreeMap<String, Train> (Lectures 20-22, 47-48)
 * 2. ListIterator<Train> traversal (Lectures 20-22)
 * 3. Sorting and min/max queries with Comparable, Comparator, and Collections (Lectures 23-25)
 * 4. Exception throwing and custom exceptions (Lectures 10-12)
 * 5. Lambda expressions, Method References & Stream API pipelines (Lectures 43-46)
 */
public class TrainSearchManager {

    private HashMap<String, Train> trainMap; // trainNumber -> Train
    private TreeMap<String, Train> sortedTrainMap; // sorted by trainNumber

    public TrainSearchManager() {
        this.trainMap = new HashMap<>();
        this.sortedTrainMap = new TreeMap<>();
    }

    public synchronized void addTrain(Train train) {
        if (train != null) {
            trainMap.put(train.getTrainNumber(), train);
            sortedTrainMap.put(train.getTrainNumber(), train);
        }
    }

    public synchronized Train findTrainByNumber(String trainNumber) throws TrainNotFoundException {
        if (trainNumber == null || !trainMap.containsKey(trainNumber.trim())) {
            throw new TrainNotFoundException(trainNumber, "Train service not found");
        }
        return trainMap.get(trainNumber.trim());
    }

    /**
     * Searches trains matching source and destination using Stream filter (Lectures 43-46).
     */
    public List<Train> searchByRoute(String source, String destination) {
        List<Train> matched = trainMap.values().stream()
                .filter(train -> train.getRoute() != null && train.getRoute().matches(source, destination))
                .sorted()
                .collect(Collectors.toList());
        return new ArrayList<>(matched);
    }

    /**
     * Filters trains dynamically using a Predicate functional interface / lambda (Lectures 43-44).
     */
    public List<Train> filterTrains(Predicate<Train> criteria) {
        return trainMap.values().stream()
                .filter(criteria)
                .sorted(Comparator.comparingDouble(Train::getBaseFare))
                .collect(Collectors.toList());
    }

    /**
     * Returns distinct station codes served across all trains via flatMap + distinct + sorted (Lectures 45-46).
     */
    public List<String> getDistinctStationsServed() {
        return trainMap.values().stream()
                .filter(t -> t.getRoute() != null)
                .flatMap(t -> t.getRoute().getOrderedStations().stream())
                .distinct()
                .sorted()
                .collect(Collectors.toList());
    }

    /**
     * Returns a paginated slice of trains sorted by fare using skip() and limit() (Lectures 45-46).
     */
    public List<Train> getTrainsByFarePage(int pageNumber, int pageSize) {
        int safePage = Math.max(1, pageNumber);
        int safeSize = Math.max(1, pageSize);
        return sortedTrainMap.values().stream()
                .sorted(Comparator.comparingDouble(Train::getBaseFare).thenComparing(Train::getTrainName))
                .skip((long) (safePage - 1) * safeSize)
                .limit(safeSize)
                .collect(Collectors.toList());
    }

    /**
     * Returns all trains sorted naturally by Train Number using TreeMap's maintained ordering.
     */
    public List<Train> getAllTrainsSortedByNumber() {
        return new ArrayList<>(sortedTrainMap.values());
    }

    /**
     * Returns all trains sorted by base fare using Collections.sort and TrainFareComparator.
     */
    public List<Train> getAllTrainsSortedByFare() {
        ArrayList<Train> list = new ArrayList<>(trainMap.values());
        Collections.sort(list, new TrainFareComparator());
        return list;
    }

    /**
     * Returns the train with the lowest base fare using Collections.min and TrainFareComparator.
     */
    public Train getCheapestTrain() {
        if (trainMap.isEmpty()) {
            return null;
        }
        return Collections.min(trainMap.values(), new TrainFareComparator());
    }

    /**
     * Returns the train with the highest base fare using Collections.max and TrainFareComparator.
     */
    public Train getCostliestTrain() {
        if (trainMap.isEmpty()) {
            return null;
        }
        return Collections.max(trainMap.values(), new TrainFareComparator());
    }

    /**
     * Displays all registered trains in a formatted table.
     * Demonstrates ListIterator<Train> and Collections.min/max (Lectures 20-25).
     */
    public void displayAllTrains() {
        List<Train> list = getAllTrainsSortedByNumber();
        System.out.println("========================================================================================================");
        System.out.println("                                       AVAILABLE TRAIN SERVICES                                         ");
        System.out.println("========================================================================================================");
        System.out.println(String.format("%-6s | %-24s | %-22s | %-11s | %-11s | %-12s | %s",
                "TRAIN", "NAME", "ROUTE", "DEP", "ARR", "BASE FARE", "SEATS (GEN / TATKAL)"));
        System.out.println("--------------------------------------------------------------------------------------------------------");

        ListIterator<Train> listIterator = list.listIterator();
        while (listIterator.hasNext()) {
            Train t = listIterator.next();
            System.out.println(t.toString());
        }
        if (!list.isEmpty()) {
            Train cheapest = getCheapestTrain();
            Train costliest = getCostliestTrain();
            System.out.println("--------------------------------------------------------------------------------------------------------");
            System.out.println(String.format("Fare Range -> Lowest: %s (Rs. %.2f) | Highest: %s (Rs. %.2f)",
                    cheapest.getTrainNumber(), cheapest.getBaseFare(),
                    costliest.getTrainNumber(), costliest.getBaseFare()));
        }
        System.out.println("========================================================================================================");
    }
}
