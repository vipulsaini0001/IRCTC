package com.irctc.service;

import java.util.List;
import com.irctc.exception.InvalidCancellationException;
import com.irctc.exception.ReservationException;
import com.irctc.model.Booking;
import com.irctc.model.BookingRequest;
import com.irctc.model.Ticket;

/**
 * Reservable interface defines the contract for railway reservation operations.
 * Demonstrates:
 * 1. User-defined interface declaration and abstraction (Lectures 1-5)
 * 2. Loose coupling and interface polymorphism (Lectures 1-5)
 * 3. Type-safe Generics (Lectures 47-48).
 */
public interface Reservable {

    Ticket bookTicket(BookingRequest request) throws ReservationException;

    double cancelTicket(String pnr) throws InvalidCancellationException;

    Ticket getTicketByPnr(String pnr);

    List<Booking> getUserBookings(String username);
}
