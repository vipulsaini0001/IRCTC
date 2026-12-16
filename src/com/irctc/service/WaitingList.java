package com.irctc.service;

import java.util.List;
import java.util.Queue;
import com.irctc.model.Passenger;
import com.irctc.utility.PassengerPriorityComparator;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Iterator;
import java.util.PriorityQueue;

/**
 * WaitingList encapsulates advanced queue management for waitlisted passengers.
 * Demonstrates:
 * 1. Queue interface (Lectures 20-22)
 * 2. Deque interface with ArrayDeque implementation (Lectures 20-22):
 *    Supports standard FIFO waiting list (addLast) and Tatkal Emergency Quota (addFirst).
 * 3. PriorityQueue with PassengerPriorityComparator (Lectures 20-25):
 *    Prioritizes Senior Citizens and urgent bookings during seat re-allocations.
 * 4. Thread-Safe synchronized execution (Lectures 30-31).
 */
public class WaitingList {

    private String trainNumber;

    // Deque: Allows double-ended operations for normal (rear) and emergency (front) allocations (Lectures 20-22, 47-48)
    private Deque<Passenger> waitingDeque;

    // PriorityQueue: Prioritizes passengers based on age/seniority (Lectures 20-25, 47-48)
    private PriorityQueue<Passenger> priorityWaitingQueue;

    private int counter;

    public WaitingList(String trainNumber) {
        this.trainNumber = trainNumber;
        this.waitingDeque = new ArrayDeque<>();
        this.priorityWaitingQueue = new PriorityQueue<>(11, new PassengerPriorityComparator());
        this.counter = 0;
    }

    /**
     * Standard waiting list insertion at the rear of Deque.
     */
    public synchronized void addPassenger(Passenger passenger) {
        if (passenger != null) {
            counter++;
            passenger.setBookingStatus("WAITING_LIST");
            passenger.setWaitingListNumber(counter);

            // Add to rear of Deque (FIFO)
            waitingDeque.addLast(passenger);

            // Also maintain in PriorityQueue for demographic prioritization
            priorityWaitingQueue.offer(passenger);
        }
    }

    /**
     * Emergency / Tatkal VIP quota insertion at the FRONT of Deque.
     * Demonstrates Deque.addFirst() (Lectures 20-22).
     */
    public synchronized void addEmergencyTatkalPassenger(Passenger passenger) {
        if (passenger != null) {
            counter++;
            passenger.setBookingStatus("WAITING_LIST (EMERGENCY_TATKAL)");
            passenger.setWaitingListNumber(1);

            // Insert at front of Deque so they are promoted first
            waitingDeque.addFirst(passenger);
            priorityWaitingQueue.offer(passenger);
        }
    }

    /**
     * Retrieves and removes the next standard FIFO waitlisted passenger.
     * Demonstrates Deque.pollFirst() (Lectures 20-22).
     */
    public synchronized Passenger pollNextPassenger() {
        Passenger p = waitingDeque.pollFirst();
        if (p != null) {
            priorityWaitingQueue.remove(p);
        }
        return p;
    }

    /**
     * Retrieves and removes the highest priority passenger (Senior Citizen first).
     * Demonstrates PriorityQueue.poll() (Lectures 20-22).
     */
    public synchronized Passenger pollPriorityPassenger() {
        Passenger p = priorityWaitingQueue.poll();
        if (p != null) {
            waitingDeque.remove(p);
        }
        return p;
    }

    public synchronized Passenger peekNextPassenger() {
        return waitingDeque.peekFirst();
    }

    public synchronized Passenger peekPriorityPassenger() {
        return priorityWaitingQueue.peek();
    }

    public synchronized boolean removePassenger(Passenger passenger) {
        if (passenger == null) {
            return false;
        }
        boolean removedFromDeque = waitingDeque.remove(passenger);
        priorityWaitingQueue.remove(passenger);
        return removedFromDeque;
    }

    public synchronized int getWaitingListSize() {
        return waitingDeque.size();
    }

    public synchronized int getPriorityQueueSize() {
        return priorityWaitingQueue.size();
    }

    public synchronized boolean isEmpty() {
        return waitingDeque.isEmpty();
    }

    public synchronized List<Passenger> getSnapshot() {
        ArrayList<Passenger> list = new ArrayList<>();
        Iterator<Passenger> it = waitingDeque.iterator();
        while (it.hasNext()) {
            list.add(it.next());
        }
        return list;
    }

    public synchronized Deque<Passenger> getWaitingDeque() {
        return waitingDeque;
    }

    public synchronized Queue<Passenger> getPriorityWaitingQueue() {
        return priorityWaitingQueue;
    }

    public String getTrainNumber() {
        return trainNumber;
    }
}
