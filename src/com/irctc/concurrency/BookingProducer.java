package com.irctc.concurrency;

import java.util.List;
import com.irctc.model.BookingRequest;
import java.util.ArrayList;
import java.util.Iterator;

/**
 * BookingProducer enqueues incoming reservation requests into the BookingProcessor.
 * Demonstrates:
 * 1. Runnable interface and run() method (Lectures 26-27)
 * 2. Thread.sleep() and InterruptedException handling (Lectures 26-27)
 * 3. Inter-thread producer execution (Lectures 32-33)
 */
public class BookingProducer implements Runnable {

    private BookingProcessor processor;
    private List<BookingRequest> requestsToProduce;
    private String producerName;

    public BookingProducer(String producerName, BookingProcessor processor, List<BookingRequest> requestsToProduce) {
        this.producerName = producerName;
        this.processor = processor;
        this.requestsToProduce = (requestsToProduce != null) ? requestsToProduce : new ArrayList<>();
    }

    @Override
    public void run() {
        System.out.println(">> [PRODUCER STARTED] " + producerName + " is ready to submit "
                + requestsToProduce.size() + " booking requests.");

        Iterator<BookingRequest> it = requestsToProduce.iterator();
        while (it.hasNext()) {
            BookingRequest req = it.next();
            try {
                // Simulate network latency / user typing delay
                Thread.sleep(150);

                processor.produce(req);
            } catch (InterruptedException ie) {
                System.out.println(">> [PRODUCER INTERRUPTED] " + producerName + " received interrupt signal.");
                Thread.currentThread().interrupt();
                break;
            }
        }

        System.out.println(">> [PRODUCER FINISHED] " + producerName + " has finished producing all requests.");
    }
}
