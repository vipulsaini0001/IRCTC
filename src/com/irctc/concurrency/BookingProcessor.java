package com.irctc.concurrency;

import com.irctc.model.BookingRequest;
import java.util.LinkedList;

/**
 * Shared bounded buffer implementing Producer-Consumer coordination.
 * Demonstrates:
 * 1. Inter-Thread Communication with wait(), notify(), and notifyAll() (Lectures 32-33)
 * 2. Guarded Blocks and Condition Synchronization (Lectures 32-33)
 * 3. Monitor lock and Critical section safety (Lectures 30-31)
 * 4. Correct Monitor usage: notify() for single thread handoff vs notifyAll() for broadcast state changes.
 */
public class BookingProcessor {

    private LinkedList<BookingRequest> requestQueue;
    private int capacity;
    private boolean isShutdown;

    public BookingProcessor(int capacity) {
        this.capacity = capacity;
        this.requestQueue = new LinkedList<>();
        this.isShutdown = false;
    }

    /**
     * Standard producer method: Inserts booking request into bounded buffer and notifies all threads.
     * Demonstrates wait() and notifyAll() (Lectures 32-33).
     */
    public synchronized void produce(BookingRequest request) throws InterruptedException {
        // Guarded condition: wait while buffer is full
        while (requestQueue.size() >= capacity && !isShutdown) {
            System.out.println(">> [PRODUCER WAITING] Buffer full (size=" + requestQueue.size() + "). Thread waiting...");
            wait();
        }

        if (isShutdown) {
            return;
        }

        requestQueue.addLast(request);
        System.out.println(">> [PRODUCER ENQUEUED] Request ID: " + request.getRequestId()
                + " | Train: " + request.getTrainNumber() + " | Current Queue Size: " + requestQueue.size());

        // Notify all waiting threads of state change
        notifyAll();
    }

    /**
     * Producer method demonstrating notify() for single-worker wake-up.
     * Used when exactly one consumer thread needs to be awakened for a newly arrived request.
     * Demonstrates wait() and notify() (Lectures 32-33).
     */
    public synchronized void produceWithSingleNotification(BookingRequest request) throws InterruptedException {
        while (requestQueue.size() >= capacity && !isShutdown) {
            wait();
        }

        if (isShutdown) {
            return;
        }

        requestQueue.addLast(request);

        // Targeted wake-up: Awaken a single waiting thread on this monitor
        notify();
    }

    /**
     * Standard consumer method: Retrieves and removes booking request and notifies all waiting producers.
     * Demonstrates wait() and notifyAll() (Lectures 32-33).
     */
    public synchronized BookingRequest consume() throws InterruptedException {
        // Guarded condition: wait while buffer is empty
        while (requestQueue.isEmpty() && !isShutdown) {
            wait();
        }

        if (requestQueue.isEmpty() && isShutdown) {
            return null;
        }

        BookingRequest request = requestQueue.removeFirst();
        System.out.println(">> [CONSUMER DEQUEUED] Processing Request ID: " + request.getRequestId()
                + " | Remaining Queue Size: " + requestQueue.size());

        // Notify all waiting threads
        notifyAll();
        return request;
    }

    /**
     * Consumer method demonstrating notify() for single-worker wake-up.
     * Signals one waiting producer that a single buffer slot has been freed.
     * Demonstrates wait() and notify() (Lectures 32-33).
     */
    public synchronized BookingRequest consumeWithSingleNotification() throws InterruptedException {
        while (requestQueue.isEmpty() && !isShutdown) {
            wait();
        }

        if (requestQueue.isEmpty() && isShutdown) {
            return null;
        }

        BookingRequest request = requestQueue.removeFirst();

        // Targeted wake-up: Awaken exactly one waiting producer
        notify();
        return request;
    }

    /**
     * Gracefully signals threads that processing is closing using broadcast notifyAll().
     */
    public synchronized void shutdown() {
        this.isShutdown = true;
        notifyAll();
    }

    public synchronized int getQueueSize() {
        return requestQueue.size();
    }

    public synchronized boolean isShutdown() {
        return isShutdown;
    }
}
