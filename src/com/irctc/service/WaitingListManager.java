package com.irctc.service;

import java.util.List;
import com.irctc.model.Passenger;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * WaitingListManager manages waiting list queues across all trains.
 * Demonstrates:
 * 1. Map interface and generic HashMap&lt;String, WaitingList&gt; (Lectures 20-22)
 * 2. Safe queue management and synchronization (Lectures 30-31)
 * 3. List traversal using Iterator, including Iterator.remove() for in-place purges.
 */
public class WaitingListManager {

    private HashMap<String, WaitingList> waitingLists; // trainNumber -> WaitingList

    public WaitingListManager() {
        this.waitingLists = new HashMap<>();
    }

    public synchronized WaitingList getOrCreateWaitingList(String trainNumber) {
        WaitingList wl = waitingLists.get(trainNumber);
        if (wl == null) {
            wl = new WaitingList(trainNumber);
            waitingLists.put(trainNumber, wl);
        }
        return wl;
    }

    public synchronized void addToWaitingList(String trainNumber, Passenger passenger) {
        WaitingList wl = getOrCreateWaitingList(trainNumber);
        wl.addPassenger(passenger);
    }

    public synchronized Passenger promoteNextPassenger(String trainNumber) {
        WaitingList wl = waitingLists.get(trainNumber);
        if (wl != null && !wl.isEmpty()) {
            return wl.pollNextPassenger();
        }
        return null;
    }

    public synchronized int getWaitingCount(String trainNumber) {
        WaitingList wl = waitingLists.get(trainNumber);
        return (wl != null) ? wl.getWaitingListSize() : 0;
    }

    public void displayWaitingList(String trainNumber) {
        WaitingList wl = waitingLists.get(trainNumber);
        System.out.println("==========================================================================");
        System.out.println("                   WAITING LIST FOR TRAIN: " + trainNumber);
        System.out.println("==========================================================================");
        if (wl == null || wl.isEmpty()) {
            System.out.println("No passengers currently on the waiting list.");
        } else {
            List<Passenger> snapshot = wl.getSnapshot();
            Iterator<Passenger> it = snapshot.iterator();
            while (it.hasNext()) {
                Passenger p = it.next();
                System.out.println(p.toString());
            }
            Passenger priorityTop = wl.peekPriorityPassenger();
            if (priorityTop != null) {
                System.out.println("--------------------------------------------------------------------------");
                System.out.println("PriorityQueue Top (Senior/Age Priority): " + priorityTop.getName()
                        + " (Age: " + priorityTop.getAge() + ", ID: " + priorityTop.getPassengerId() + ")");
            }
        }
        System.out.println("==========================================================================");
    }

    /**
     * Housekeeping utility: removes waiting-list entries for trains whose
     * queue has emptied out (e.g. after all waitlisted passengers were
     * promoted or cancelled), so the map doesn't keep growing with dead
     * entries over a long-running session.
     *
     * Demonstrates Iterator.remove() for safe in-place removal while
     * traversing a Map's entrySet (removing via a for-each loop here would
     * throw ConcurrentModificationException).
     *
     * @return the number of empty waiting lists purged
     */
    public synchronized int purgeEmptyWaitingLists() {
        int purged = 0;
        Iterator<Map.Entry<String, WaitingList>> it = waitingLists.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, WaitingList> entry = it.next();
            if (entry.getValue().isEmpty()) {
                it.remove();
                purged++;
            }
        }
        return purged;
    }
}
