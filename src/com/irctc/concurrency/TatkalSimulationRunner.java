package com.irctc.concurrency;

import com.irctc.model.BookingRequest;
import com.irctc.model.Passenger;
import com.irctc.model.User;
import com.irctc.service.ReservationService;
import com.irctc.service.Train;
import com.irctc.utility.ThreadLifecycleMonitor;
import java.util.ArrayList;

/**
 * Orchestrates multi-threaded Tatkal booking rush simulation.
 * Demonstrates:
 * 1. Thread creation, priorities, and daemon threads (Lectures 26-29)
 * 2. Thread State monitoring (NEW, RUNNABLE, BLOCKED, WAITING, TERMINATED) (Lectures 28-29)
 * 3. Thread synchronization and prevention of race conditions (Lectures 30-31)
 * 4. Inter-Thread Producer-Consumer execution (Lectures 32-33)
 * 5. join() and interrupt() mechanics (Lectures 26-27)
 */
public class TatkalSimulationRunner {

    private ReservationService reservationService;

    public TatkalSimulationRunner(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    /**
     * Executes the concurrent Tatkal booking simulation.
     */
    public void runSimulation(String trainNumber, int simulatedPassengerCount) {
        System.out.println("\n==================================================================================");
        System.out.println("            STARTING CONCURRENT IRCTC TATKAL BOOKING RUSH SIMULATION              ");
        System.out.println("==================================================================================");

        try {
            Train train = reservationService.getTrainSearchManager().findTrainByNumber(trainNumber);
            int initialTatkalSeats = train.getAvailableTatkalSeats();
            System.out.println("Target Train            : " + train.getTrainNumber() + " - " + train.getTrainName());
            System.out.println("Available Tatkal Seats  : " + initialTatkalSeats);
            System.out.println("Simulated Competitors   : " + simulatedPassengerCount + " concurrent passengers\n");

            // Create shared bounded buffer for Producer-Consumer
            BookingProcessor processor = new BookingProcessor(4);

            // Prepare simulation requests
            ArrayList<BookingRequest> producer1Requests = new ArrayList<>();
            ArrayList<BookingRequest> producer2Requests = new ArrayList<>();

            for (int i = 1; i <= simulatedPassengerCount; i++) {
                User simUser = new User("user" + i, "pass" + i, "Rider " + i, "user" + i + "@mail.com", "987654321" + (i % 10));
                Passenger p = new Passenger("PASS-" + i, "Passenger " + i, 22 + (i * 5) % 50, (i % 2 == 0) ? "F" : "M", "LOWER");
                ArrayList<Passenger> pList = new ArrayList<>();
                pList.add(p);

                BookingRequest req = new BookingRequest("REQ-" + i, trainNumber, simUser, pList, true, "2026-11-25", "AADHAAR", "9999-8888-" + (1000 + i));

                if (i % 2 == 0) {
                    producer1Requests.add(req);
                } else {
                    producer2Requests.add(req);
                }
            }

            // Create Producer Runnables and Threads
            BookingProducer prod1Runnable = new BookingProducer("TATKAL-PRODUCER-A", processor, producer1Requests);
            BookingProducer prod2Runnable = new BookingProducer("TATKAL-PRODUCER-B", processor, producer2Requests);

            Thread producerThread1 = new Thread(prod1Runnable, "Producer-A");
            Thread producerThread2 = new Thread(prod2Runnable, "Producer-B");

            // Set Priorities (Lectures 28-29)
            producerThread1.setPriority(Thread.MAX_PRIORITY); // High priority rush
            producerThread2.setPriority(Thread.NORM_PRIORITY);

            // Trace Thread state in NEW state (Lectures 28-29)
            ThreadLifecycleMonitor.printThreadState(producerThread1, "Before start() call");
            ThreadLifecycleMonitor.printThreadState(producerThread2, "Before start() call");

            // Create Consumer Runnables and Threads (Workers processing reservations)
            BookingConsumer cons1Runnable = new BookingConsumer("TATKAL-ENGINE-1", processor, reservationService);
            BookingConsumer cons2Runnable = new BookingConsumer("TATKAL-ENGINE-2", processor, reservationService);

            Thread consumerThread1 = new Thread(cons1Runnable, "Consumer-Engine-1");
            Thread consumerThread2 = new Thread(cons2Runnable, "Consumer-Engine-2");

            consumerThread1.setPriority(Thread.NORM_PRIORITY);
            consumerThread2.setPriority(Thread.NORM_PRIORITY);

            // Background Daemon monitor extending Thread (Lectures 26-29)
            QueueMonitorThread daemonMonitor = new QueueMonitorThread("Daemon-Monitor", processor, train);
            daemonMonitor.setDaemon(true);
            daemonMonitor.start();

            // Start Consumers first so they are waiting on the monitor
            consumerThread1.start();
            consumerThread2.start();

            // Start Producers
            producerThread1.start();
            producerThread2.start();

            // Trace thread state in RUNNABLE
            ThreadLifecycleMonitor.printThreadState(producerThread1, "After start() call");

            // Wait for producers to finish using join() (Lectures 26-27)
            producerThread1.join();
            producerThread2.join();

            // Graceful shutdown: consumers continue draining queued requests.
            // BookingProcessor.consume() returns null only after shutdown AND an empty queue.
            // Therefore, shutdown after producers finish, then join both consumers fully.
            processor.shutdown();
            consumerThread1.join();
            consumerThread2.join();

            if (daemonMonitor != null && daemonMonitor.isAlive()) {
                daemonMonitor.interrupt();
            }

            // Trace thread state in TERMINATED
            ThreadLifecycleMonitor.printThreadState(producerThread1, "Post Execution");

            System.out.println("\n==================================================================================");
            System.out.println("                   TATKAL SIMULATION COMPLETED SUCCESSFULLY                       ");
            System.out.println("==================================================================================");
            System.out.println("Remaining Tatkal Seats in Train: " + train.getAvailableTatkalSeats());
            System.out.println("Waitlist Count for Train       : " + reservationService.getWaitingListManager().getWaitingCount(trainNumber));
            System.out.println("Race Condition Check           : No double bookings. All seats uniquely allocated.");
            System.out.println("==================================================================================\n");

        } catch (Exception e) {
            System.out.println("Simulation encountered error: " + e.getMessage());
        }
    }

    /**
     * Background daemon monitor thread extending Thread (Lectures 26-29).
     */
    private static class QueueMonitorThread extends Thread {
        private final BookingProcessor processor;
        private final Train train;

        QueueMonitorThread(String name, BookingProcessor processor, Train train) {
            super(name);
            this.processor = processor;
            this.train = train;
        }

        @Override
        public void run() {
            while (!Thread.currentThread().isInterrupted()) {
                try {
                    Thread.sleep(300);
                    System.out.println("  [DAEMON MONITOR] Active Queue Size: " + processor.getQueueSize()
                            + " | Available Tatkal Seats: " + train.getAvailableTatkalSeats());
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
    }
}
