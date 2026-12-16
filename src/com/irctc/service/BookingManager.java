package com.irctc.service;

import java.util.Set;
import com.irctc.model.Booking;
import com.irctc.model.Passenger;
import com.irctc.model.Ticket;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * BookingManager maintains the repository of booked tickets and transactions.
 * Demonstrates:
 * 1. LinkedHashMap<String, Ticket>, HashMap<String, Booking>, TreeSet<String> (Lectures 16-22, 47-48)
 * 2. Thread-Safe synchronized registries (Lectures 30-31)
 * 3. Functional Interface, Lambdas, Streams, Method References & Bounded Wildcards (Lectures 43-48)
 */
public class BookingManager {

    @FunctionalInterface
    public interface TicketRule {
        boolean matches(Ticket ticket);
    }

    private LinkedHashMap<String, Ticket> pnrTicketMap;
    private HashMap<String, Booking> bookingRecordMap;
    private TreeSet<String> allIssuedPnrs;

    public BookingManager() {
        this.pnrTicketMap = new LinkedHashMap<>();
        this.bookingRecordMap = new HashMap<>();
        this.allIssuedPnrs = new TreeSet<>();
    }

    public synchronized void recordBooking(Ticket ticket, Booking booking) {
        if (ticket != null) {
            pnrTicketMap.put(ticket.getPnr(), ticket);
            allIssuedPnrs.add(ticket.getPnr());
        }
        if (booking != null) {
            bookingRecordMap.put(booking.getBookingId(), booking);
        }
    }

    public synchronized Ticket getTicketByPnr(String pnr) {
        if (pnr == null) {
            return null;
        }
        return pnrTicketMap.get(pnr.trim());
    }

    public synchronized Booking getBookingById(String bookingId) {
        if (bookingId == null) {
            return null;
        }
        return bookingRecordMap.get(bookingId.trim());
    }

    /**
     * Retrieves all bookings made by a specific user using Iterator traversal (Lectures 20-22).
     */
    public synchronized List<Booking> getBookingsByUser(String username) {
        ArrayList<Booking> userBookings = new ArrayList<>();
        if (username == null) {
            return userBookings;
        }

        Iterator<Booking> it = bookingRecordMap.values().iterator();
        while (it.hasNext()) {
            Booking b = it.next();
            if (username.equalsIgnoreCase(b.getUserId())) {
                userBookings.add(b);
            }
        }
        return userBookings;
    }

    public synchronized List<Ticket> getAllTickets() {
        return new ArrayList<>(pnrTicketMap.values());
    }

    public synchronized List<Booking> getAllBookings() {
        return new ArrayList<>(bookingRecordMap.values());
    }

    public synchronized Set<String> getAllIssuedPnrs() {
        return new TreeSet<>(allIssuedPnrs);
    }

    public synchronized int getTotalBookingsCount() {
        return bookingRecordMap.size();
    }

    public synchronized List<Ticket> getActiveTickets() {
        List<Ticket> active = filterTickets(getAllTickets(),
                t -> t.getBookingStatus() != null && !"CANCELLED".equalsIgnoreCase(t.getBookingStatus()));
        return sortCopy(active);
    }

    public synchronized List<Booking> getTopBookingsPage(int skip, int limit) {
        return bookingRecordMap.values().stream()
                .sorted(Comparator.comparingDouble(Booking::getTotalFare).reversed())
                .skip(Math.max(0, skip))
                .limit(Math.max(1, limit))
                .collect(Collectors.toList());
    }

    public synchronized List<String> getDistinctSeniorPassengers() {
        return getActiveTickets().stream()
                .flatMap(t -> t.getPassengerList().stream())
                .filter(Passenger::isSeniorCitizen)
                .map(Passenger::getName)
                .distinct()
                .sorted()
                .collect(Collectors.toList());
    }

    public static <T extends Comparable<T>> List<T> sortCopy(List<T> items) {
        return items.stream()
                .sorted()
                .collect(Collectors.toList());
    }

    public static List<Ticket> filterTickets(List<Ticket> tickets, TicketRule rule) {
        return tickets.stream()
                .filter(rule::matches)
                .collect(Collectors.toList());
    }

    public static double sumTicketFares(List<? extends Ticket> tickets) {
        if (tickets == null) {
            return 0.0;
        }
        return tickets.stream()
                .mapToDouble(Ticket::getTotalFare)
                .sum();
    }
}
