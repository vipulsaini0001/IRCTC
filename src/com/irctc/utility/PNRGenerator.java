package com.irctc.utility;

import java.util.TreeSet;

/**
 * PNRGenerator creates guaranteed unique 10-digit PNR numbers.
 * Demonstrates:
 * 1. Static variables and Methods (Lectures 1-5)
 * 2. String formatting and StringBuilder (Lectures 6-9)
 * 3. TreeSet<String> for uniqueness and natural sorting (Lectures 16-19, 47-48)
 * 4. Thread-Safe synchronized generation (Lectures 30-31)
 */
public class PNRGenerator {

    // Prefix for IRCTC Northern / Central zones
    private static final String ZONE_PREFIX = "24";
    private static long sequenceCounter = 10000000L;

    // TreeSet<String> to maintain all issued PNRs in sorted order
    private static final TreeSet<String> issuedPnrs = new TreeSet<>();

    // Lock object for thread synchronization
    private static final Object pnrLock = new Object();

    /**
     * Generates a unique 10-digit PNR string.
     * Demonstrates synchronized critical section and atomicity (Lectures 30-31).
     */
    public static String generatePNR() {
        synchronized (pnrLock) {
            sequenceCounter++;
            long timestampPart = (System.currentTimeMillis() / 1000) % 1000000L;
            String generatedPnr = String.format("%s%04d%04d", ZONE_PREFIX, timestampPart % 10000, sequenceCounter % 10000);

            // In rare case of collision, increment counter and regenerate
            while (issuedPnrs.contains(generatedPnr) || generatedPnr.length() != 10) {
                sequenceCounter++;
                generatedPnr = String.format("%s%08d", ZONE_PREFIX, sequenceCounter % 100000000L);
            }

            issuedPnrs.add(generatedPnr);
            return generatedPnr;
        }
    }

    /**
     * Registers an existing PNR (e.g., hydrated from MySQL on startup) to avoid duplicates across restarts.
     */
    public static void registerExistingPNR(String pnr) {
        if (pnr == null || pnr.length() != 10) {
            return;
        }
        synchronized (pnrLock) {
            issuedPnrs.add(pnr);
        }
    }

    /**
     * Verifies if a PNR exists in the issued registry.
     */
    public static boolean isValidPNR(String pnr) {
        if (pnr == null || pnr.length() != 10) {
            return false;
        }
        synchronized (pnrLock) {
            return issuedPnrs.contains(pnr);
        }
    }

    /**
     * Returns total count of issued PNRs.
     */
    public static int getTotalIssuedPNRs() {
        synchronized (pnrLock) {
            return issuedPnrs.size();
        }
    }
}
